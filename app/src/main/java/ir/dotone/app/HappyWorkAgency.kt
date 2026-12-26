package ir.dotone.app

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private data class AgencyOrder(
    val id: String, val client: String, val service: String, val budget: Double,
    val worker: String, val workerCost: Double, val commissionPct: Double, val status: String, val createdAt: Long
)
private data class AgencyWorker(val id: String, val name: String, val skills: String, val languages: String, val rate: Double)

private object AgencyStore {
    private const val PREFS = "happywork_agency_v1"
    fun orders(context: Context): List<AgencyOrder> = runCatching {
        val a = JSONArray(context.getSharedPreferences(PREFS, 0).getString("orders", "[]"))
        (0 until a.length()).map { i -> a.getJSONObject(i).let { o -> AgencyOrder(
            o.optString("id"), o.optString("client"), o.optString("service"), o.optDouble("budget"),
            o.optString("worker"), o.optDouble("workerCost"), o.optDouble("commissionPct", 15.0), o.optString("status", "جدید"), o.optLong("createdAt")
        ) } }
    }.getOrDefault(emptyList())
    fun workers(context: Context): List<AgencyWorker> = runCatching {
        val a = JSONArray(context.getSharedPreferences(PREFS, 0).getString("workers", "[]"))
        (0 until a.length()).map { i -> a.getJSONObject(i).let { o -> AgencyWorker(
            o.optString("id"), o.optString("name"), o.optString("skills"), o.optString("languages"), o.optDouble("rate")
        ) } }
    }.getOrDefault(emptyList())
    fun saveOrders(context: Context, values: List<AgencyOrder>) {
        val a = JSONArray(); values.forEach { a.put(JSONObject().put("id", it.id).put("client", it.client)
            .put("service", it.service).put("budget", it.budget).put("worker", it.worker)
            .put("workerCost", it.workerCost).put("commissionPct", it.commissionPct).put("status", it.status).put("createdAt", it.createdAt)) }
        context.getSharedPreferences(PREFS, 0).edit().putString("orders", a.toString()).apply()
    }
    fun saveWorkers(context: Context, values: List<AgencyWorker>) {
        val a = JSONArray(); values.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name)
            .put("skills", it.skills).put("languages", it.languages).put("rate", it.rate)) }
        context.getSharedPreferences(PREFS, 0).edit().putString("workers", a.toString()).apply()
    }
}

@Composable
fun HappyWorkAgencyScreen(padding: PaddingValues) {
    val context = LocalContext.current
    var orders by remember { mutableStateOf(AgencyStore.orders(context)) }
    var workers by remember { mutableStateOf(AgencyStore.workers(context)) }
    var client by remember { mutableStateOf("") }
    var service by remember { mutableStateOf("ترجمه و بومی‌سازی") }
    var budgetText by remember { mutableStateOf("500") }
    var workerName by remember { mutableStateOf("") }
    var workerCostText by remember { mutableStateOf("350") }
        var wName by remember { mutableStateOf("") }
    var wSkills by remember { mutableStateOf("") }
    var wLanguages by remember { mutableStateOf("انگلیسی، فارسی") }
    var wRate by remember { mutableStateOf("20") }
    var commission by remember { mutableFloatStateOf(15f) }
    var page by remember { mutableStateOf(0) }
    var message by remember { mutableStateOf("اطلاعات سفارش‌ها و متخصصان روی همین دستگاه ذخیره می‌شود.") }
    val budget = budgetText.toDoubleOrNull() ?: 0.0
    val contractorCost = workerCostText.toDoubleOrNull() ?: 0.0
    val fee = budget * commission / 100.0
    val netBeforeOverheads = budget - contractorCost
        val openOrders = orders.count { it.status != "تکمیل‌شده" && it.status != "لغوشده" }
    val totalRevenue = orders.sumOf { it.budget * it.commissionPct / 100.0 }
    val candidateWorkers = workers.sortedByDescending { worker ->
        val terms = service.lowercase().split(Regex("[^\\p{L}\\p{N}]+" )).filter { it.length > 2 }
        terms.count { worker.skills.lowercase().contains(it) } * 10 - worker.rate.toInt().coerceAtMost(100)
    }

    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("بنگاه هوشمند خوشبختی", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("HappyWork Agency • بازار جهانی خدمات آنلاین و دورکاری", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {}, label = { Text("فقط آنلاین") }, leadingIcon = { Icon(Icons.Default.Cloud, null) })
                AssistChip(onClick = {}, label = { Text("کمیسیون ${commission.toInt()}٪") }, leadingIcon = { Icon(Icons.Default.Percent, null) })
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AgencyMetric("کل سفارش‌ها", orders.size.toString(), Modifier.weight(1f))
                AgencyMetric("در جریان", openOrders.toString(), Modifier.weight(1f))
                AgencyMetric("کمیسیون ثبت‌شده", "${fmt(totalRevenue)} €", Modifier.weight(1f))
            }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تنظیمات بنگاه", fontWeight = FontWeight.Bold)
                Text("نوع فعالیت: فقط آنلاین و دورکاری — این محدودیت در ثبت سفارش اعمال شده است.", fontSize = 12.sp)
                Text("درصد کمیسیون: ${commission.toInt()}٪")
                Slider(value = commission, onValueChange = { commission = it }, valueRange = 5f..30f, steps = 24)
                Text("درصد ۱۵ به‌عنوان مقدار پیش‌فرض انتخاب شده؛ برای هر سفارش قابل تغییر است.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = page == 0, onClick = { page = 0 }, label = { Text("سفارش جدید") })
                FilterChip(selected = page == 1, onClick = { page = 1 }, label = { Text("متخصصان") })
                FilterChip(selected = page == 2, onClick = { page = 2 }, label = { Text("مدیریت سفارش‌ها") })
            }
        }
        if (page == 0) {
            item {
                Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ثبت پروژه مشتری", fontWeight = FontWeight.Bold)
                    OutlinedTextField(client, { client = it }, Modifier.fillMaxWidth(), label = { Text("نام مشتری / شرکت") }, singleLine = true)
                    OutlinedTextField(service, { service = it }, Modifier.fillMaxWidth(), label = { Text("نوع خدمت آنلاین") })
                    OutlinedTextField(budgetText, { budgetText = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.fillMaxWidth(), label = { Text("بودجه مشتری (یورو)") }, singleLine = true)
                    OutlinedTextField(workerName, { workerName = it }, Modifier.fillMaxWidth(), label = { Text("نام مجری منتخب (اختیاری)") }, singleLine = true)
                    OutlinedTextField(workerCostText, { workerCostText = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.fillMaxWidth(), label = { Text("هزینه توافقی مجری (یورو)") }, singleLine = true)
                    Text("کمیسیون بنگاه: ${fmt(fee)} €  |  سهم باقی‌مانده پس از هزینه مجری: ${fmt(netBeforeOverheads)} €", fontWeight = FontWeight.SemiBold)
                    Text("این محاسبه قبل از مالیات، کارمزد پرداخت، بازپرداخت و سایر هزینه‌هاست.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(enabled = client.isNotBlank() && service.isNotBlank() && budget > 0 && contractorCost >= 0, onClick = {
                        val order = AgencyOrder(UUID.randomUUID().toString(), client.trim(), service.trim(), budget,
                            workerName.trim(), contractorCost, commission.toDouble(), "جدید", System.currentTimeMillis())
                        orders = listOf(order) + orders
                        AgencyStore.saveOrders(context, orders)
                        message = "سفارش ثبت شد. هنوز قرارداد یا تعهدی برای مشتری/مجری ایجاد نشده است."
                        client = ""; workerName = ""
                    }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("ثبت سفارش آنلاین") }
                } }
            }
            item {
                Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("تطبیق هوشمند اولیه", fontWeight = FontWeight.Bold)
                    Text("متخصصان بر اساس تطبیق واژه‌های مهارت با نوع خدمت مرتب می‌شوند. این امتیاز ساده است و تصمیم استخدام/انتخاب نهایی نیست.", fontSize = 11.sp)
                    if (candidateWorkers.isEmpty()) Text("هنوز متخصصی ثبت نشده است؛ از تب متخصصان، پروفایل بساز.")
                    candidateWorkers.take(5).forEach { w ->
                        ListItem(headlineContent = { Text(w.name) }, supportingContent = { Text("${w.skills} • ${w.languages} • نرخ ${fmt(w.rate)} €/ساعت") }, leadingContent = { Icon(Icons.Default.Person, null) })
                    }
                } }
            }
        } else if (page == 1) {
            item {
                Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ثبت متخصص دورکار", fontWeight = FontWeight.Bold)
                    OutlinedTextField(wName, { wName = it }, Modifier.fillMaxWidth(), label = { Text("نام یا شناسه نمایشی") }, singleLine = true)
                    OutlinedTextField(wSkills, { wSkills = it }, Modifier.fillMaxWidth(), label = { Text("مهارت‌ها (مثلاً ترجمه، طراحی وب، برنامه‌نویسی)") })
                    OutlinedTextField(wLanguages, { wLanguages = it }, Modifier.fillMaxWidth(), label = { Text("زبان‌ها") })
                    OutlinedTextField(wRate, { wRate = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.fillMaxWidth(), label = { Text("نرخ ساعتی پیشنهادی (یورو)") }, singleLine = true)
                    Button(enabled = wName.isNotBlank() && wSkills.isNotBlank() && (wRate.toDoubleOrNull() ?: 0.0) > 0, onClick = {
                        workers = listOf(AgencyWorker(UUID.randomUUID().toString(), wName.trim(), wSkills.trim(), wLanguages.trim(), wRate.toDouble())) + workers
                        AgencyStore.saveWorkers(context, workers); wName = ""; wSkills = ""; message = "پروفایل متخصص روی دستگاه ذخیره شد؛ احراز هویت و مهارت هنوز انجام نشده است."
                    }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره پروفایل متخصص") }
                } }
            }
            items(workers, key = { it.id }) { w ->
                Card { ListItem(headlineContent = { Text(w.name, fontWeight = FontWeight.SemiBold) }, supportingContent = { Text("${w.skills}\n${w.languages} • ${fmt(w.rate)} €/h") }, trailingContent = { IconButton(onClick = { workers = workers.filterNot { it.id == w.id }; AgencyStore.saveWorkers(context, workers) }) { Icon(Icons.Default.Delete, "حذف") } }) }
            }
        } else {
            if (orders.isEmpty()) item { Text("هنوز سفارشی ثبت نشده است.") }
            items(orders, key = { it.id }) { order ->
                Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(order.service, fontWeight = FontWeight.Bold)
                    Text("مشتری: ${order.client} • بودجه: ${fmt(order.budget)} €")
                    Text("مجری: ${order.worker.ifBlank { "تعیین نشده" }} • هزینه اجرا: ${fmt(order.workerCost)} €")
                    Text("کمیسیون ثبت‌شده (${order.commissionPct.toInt()}٪): ${fmt(order.budget * order.commissionPct / 100.0)} € • مازاد قبل از هزینه‌های جانبی: ${fmt(order.budget - order.workerCost)} €", fontSize = 11.sp)
                    var expanded by remember(order.id) { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { expanded = true }) { Text("وضعیت: ${order.status}"); Icon(Icons.Default.ArrowDropDown, null) }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            listOf("جدید", "در حال بررسی", "در انتظار تأیید مشتری", "در حال اجرا", "تحویل برای بررسی", "تکمیل‌شده", "لغوشده").forEach { s ->
                                DropdownMenuItem(text = { Text(s) }, onClick = {
                                    orders = orders.map { if (it.id == order.id) it.copy(status = s) else it }; AgencyStore.saveOrders(context, orders); expanded = false
                                })
                            }
                        }
                    }
                } }
            }
        }
        item { Text(message, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp) }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("مرزهای اجرایی و اتصال‌ها", fontWeight = FontWeight.Bold)
                Text("• این نسخه: ثبت محلی سفارش و متخصص، محاسبه کمیسیون، گردش وضعیت و تطبیق اولیه مهارت‌ها.\n• کشف آگهی‌های عمومی: از تب Global Deal Hunter و APIهای عمومی موجود.\n• هنوز فعال نیست: ثبت‌نام ابری مشتری/مجری، احراز هویت، پیام‌رسانی، پرداخت امانی، فاکتور قانونی و اتصال OAuth بازارها.\n• هیچ سفارش یا پروفایل محلی به معنی مشتری/متخصص احرازشده نیست.", fontSize = 11.sp)
                Text("برای شروع، خدمات کم‌ریسک آنلاین مانند ترجمه، تولید محتوا، طراحی و اتوماسیون مناسب‌ترند. قراردادها باید نقش بنگاه، کمیسیون ۱۵٪، معیار تحویل، بازپرداخت، مالکیت فکری و حل اختلاف را روشن کنند.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
    }
}

@Composable
private fun AgencyMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) { Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    } }
}
private fun fmt(value: Double): String = String.format(Locale.US, "%,.2f", value)
