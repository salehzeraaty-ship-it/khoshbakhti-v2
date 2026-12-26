const REMOTIVE_URL = 'https://remotive.com/api/remote-jobs';
const ARBEITNOW_URL = 'https://www.arbeitnow.com/api/job-board-api';
const PROZ_URL = 'https://www.proz.com/next/api/member-mcp/om-jobs';

const stripHtml = value => String(value || '').replace(/<script[\s\S]*?<\/script>/gi, ' ').replace(/<style[\s\S]*?<\/style>/gi, ' ').replace(/<[^>]+>/g, ' ').replace(/&nbsp;/g, ' ').replace(/&amp;/g, '&').replace(/\s+/g, ' ').trim().slice(0, 5000);
const safeUrl = value => { try { const u = new URL(value); return ['https:'].includes(u.protocol) ? u.toString() : null; } catch { return null; } };
const norm = (source, x) => ({
  source, externalId: String(x.id ?? x.job_id ?? x.opportunity_id ?? x.url ?? x.link ?? ''),
  title: String(x.title || x.name || 'Untitled').slice(0, 300),
  company: String(x.company_name || x.company || x.organization || '').slice(0, 200),
  description: stripHtml(x.description || x.snippet || x.summary || ''),
  url: safeUrl(x.url || x.job_url || x.link),
  location: String(x.candidate_required_location || x.location || x.country || 'Remote').slice(0, 160),
  employmentType: String(x.job_type || x.type || '').slice(0, 80),
  tags: Array.isArray(x.tags) ? x.tags.map(t => String(t).slice(0, 60)).slice(0, 30) : (Array.isArray(x.services) ? x.services.map(t => String(t).slice(0, 60)).slice(0, 30) : []),
  publishedAt: x.publication_date || x.created_at || x.date || null
});
async function getJson(url, options = {}) {
  const response = await fetch(url, { ...options, signal: AbortSignal.timeout(15000), headers: { accept: 'application/json', ...(options.headers || {}) } });
  if (!response.ok) throw new Error(`provider_http_${response.status}`);
  return response.json();
}
async function fetchRemotive() {
  const data = await getJson(`${REMOTIVE_URL}?limit=50`);
  return (data.jobs || []).map(x => norm('remotive', { ...x, url: x.url, id: x.id } )).filter(x => x.url);
}
async function fetchArbeitnow() {
  const data = await getJson(ARBEITNOW_URL);
  return (data.data || []).map(x => norm('arbeitnow', x)).filter(x => x.url);
}
async function fetchProz() {
  if (!process.env.PROZ_API_KEY) return [];
  const data = await getJson(PROZ_URL, { method: 'POST', headers: { 'content-type': 'application/json', 'X-ProZ-API-Key': process.env.PROZ_API_KEY }, body: JSON.stringify({ query: process.env.PROZ_DEFAULT_QUERY || '', limit: 50, page: 1 }) });
  if (data.success === false) throw new Error('proz_access_denied');
  const opportunities = data.data?.opportunities || data.opportunities || [];
  return opportunities.map(x => norm('proz', x)).filter(x => x.url);
}
async function fetchAll({ skipRemotive = false } = {}) {
  const tasks = await Promise.allSettled([skipRemotive ? Promise.resolve(null) : fetchRemotive(), fetchArbeitnow(), fetchProz()]);
  const names = ['remotive', 'arbeitnow', 'proz'];
  const jobs = []; const providers = {};
  tasks.forEach((result, i) => { providers[names[i]] = names[i] === 'remotive' && skipRemotive ? 'skipped_rate_limit' : result.status === 'fulfilled' ? (names[i] === 'proz' && !process.env.PROZ_API_KEY ? 'not_configured' : 'ok') : 'error'; if (result.status === 'fulfilled' && Array.isArray(result.value)) jobs.push(...result.value); });
  return { jobs, providers };
}
module.exports = { fetchAll };
