package ir.dotone.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import java.math.RoundingMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KhoshbakhtiTheme { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { KhoshbakhtiApp() } } }
    }
}

@Composable
private fun KhoshbakhtiTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = androidx.compose.ui.graphics.Color(0xFF40D6C2),
        secondary = androidx.compose.ui.graphics.Color(0xFF7AA9FF),
        background = androidx.compose.ui.graphics.Color(0xFF0B1220),
        surface = androidx.compose.ui.graphics.Color(0xFF131E30)
    )
    MaterialTheme(colorScheme = scheme, content = content)
}

private enum class Tab(val title: String) {
    HOME("خانه"), RADAR("رادار شبکه"), GOLD("شکارچی طلای رایگان"), MARKETS("بازارها"), INCOME("درآمد"),
    MONEYLAB("Money Lab و CoinEx"), OPPORTUNITIES("فرصت‌ها"), AI_HUNTER("شکارچی درآمد AI"), ACCOUNTS("حساب‌ها، قراردادها و Atomic"),
    INCOME_AI("مدیر درآمد AI"), DEAL_HUNTER("Global Deal Hunter"), HAPPYWORK("بنگاه هوشمند خوشبختی"), SPECIALISTS("تیم متخصصان AI"), TRANSLATOR("مترجم"), WALLETS("کیف پول و آدرس‌ها"), AI("دستیار هوش مصنوعی"), SETTINGS("تنظیمات")
}

@Composable
private fun KhoshbakhtiApp() {
    var selected by remember { mutableStateOf(Tab.HOME) }
    var scanEnabled by remember { mutableStateOf(false) }
    val appContext = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { appContext.getSharedPreferences("khoshbakhti_settings", android.content.Context.MODE_PRIVATE) }
    var autoMonitor by remember { mutableStateOf(prefs.getBoolean("auto_monitor", false)) }
    var walletAddress by remember { mutableStateOf(prefs.getString("wallet_address", "") ?: "") }
    var rpcUrl by remember { mutableStateOf(prefs.getString("rpc_url", "https://cloudflare-eth.com") ?: "https://cloudflare-eth.com") }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (prefs.getBoolean("auto_income_enabled", false)) AutoIncomeEngine.start(appContext)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp)) {
                    Text("خوشبختی", fontSize = 23.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
                    Text("همه بخش‌های فعال برنامه", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                    Tab.values().forEach { tab ->
                        NavigationDrawerItem(
                            label = { Text(tab.title) },
                            selected = selected == tab,
                            icon = { Icon(when (tab) {
                                Tab.HOME -> Icons.Default.Home
                                Tab.RADAR -> Icons.Default.Search
                                Tab.GOLD -> Icons.Default.Star
                                Tab.MARKETS -> Icons.Default.CurrencyExchange
                                Tab.INCOME -> Icons.Default.AccountBalanceWallet
                                Tab.MONEYLAB -> Icons.Default.Workspaces
                                Tab.OPPORTUNITIES -> Icons.Default.Explore
                                Tab.AI_HUNTER -> Icons.Default.TrendingUp
                                Tab.ACCOUNTS -> Icons.Default.ManageAccounts
                                Tab.INCOME_AI -> Icons.Default.AutoGraph
                                Tab.DEAL_HUNTER -> Icons.Default.Business
                                Tab.HAPPYWORK -> Icons.Default.Workspaces
                                Tab.SPECIALISTS -> Icons.Default.Groups
                                Tab.TRANSLATOR -> Icons.Default.Translate
                                Tab.WALLETS -> Icons.Default.AccountBalanceWallet
                                Tab.AI -> Icons.Default.AutoAwesome
                                Tab.SETTINGS -> Icons.Default.Settings
                            }, contentDescription = tab.title) },
                            onClick = { selected = tab; scope.launch { drawerState.close() } },
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Text("بخش Crypto از منوی اصلی پنهان مانده است؛ مطابق تنظیم قبلی، وارد مسیر درآمد اصلی نشده است.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, contentDescription = "منوی اصلی") }
                    Text(selected.title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("خوشبختی", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        ) { padding ->
            when (selected) {
                Tab.HOME -> HomeScreen(padding, onRadar = { selected = Tab.RADAR })
                Tab.RADAR -> RadarScreen(padding, scanEnabled, { scanEnabled = it })
                Tab.GOLD -> LazyColumn(Modifier.fillMaxSize().padding(padding).padding(12.dp)) { item { GoldFreeHunterSection() } }
                Tab.MARKETS -> MarketsScreen(padding)
                Tab.INCOME -> IncomeScreen(padding)
                Tab.MONEYLAB -> MoneyLabScreen(padding)
                Tab.OPPORTUNITIES -> OpportunityHubScreen(padding)
                Tab.AI_HUNTER -> AIIncomeHunterScreen(padding)
                Tab.ACCOUNTS -> AccountsScreen(padding)
                Tab.INCOME_AI -> IncomeCommandCenterScreen(padding)
                Tab.DEAL_HUNTER -> GlobalDealHunterScreen(padding)
                Tab.HAPPYWORK -> ComingSoonScreen(padding)
                Tab.SPECIALISTS -> AiSpecialistHubScreen(padding)
                Tab.TRANSLATOR -> TranslatorScreen(padding)
                Tab.WALLETS -> WalletAddressesScreen(padding)
                Tab.AI -> FreeAiAssistantScreen(padding)
                Tab.SETTINGS -> SettingsScreen(padding, autoMonitor, { autoMonitor = it; AutomationScheduler.setEnabled(appContext, it) }, walletAddress, { walletAddress = it; prefs.edit().putString("wallet_address", it).apply() }, rpcUrl, { rpcUrl = it; prefs.edit().putString("rpc_url", it).apply() })
            }
        }
    }
}

@Composable
private fun GoldFreeHunterSection() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { context.getSharedPreferences("gold_free_hunter", android.content.Context.MODE_PRIVATE) }
    var offerText by remember { mutableStateOf("") }
    var taskText by remember { mutableStateOf("") }
    var referralUrl by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("عمومی") }
    var language by remember { mutableStateOf("عربی") }
    var inviteCount by remember { mutableStateOf(prefs.getInt("valid_invites", 0).toString()) }
    var busy by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf("برای تحلیل فرصت یا آماده‌سازی مأموریت، متن آن را وارد کن. استفاده از AI نیازمند کلید OpenRouter ذخیره‌شده در تب هوش مصنوعی است.") }
    var actionLabel by remember { mutableStateOf("") }
    var goldCandidates by remember { mutableStateOf(GoldCampaignRadar.fromCache(prefs.getString("campaign_candidates", "[]").orEmpty())) }
    var scanningGold by remember { mutableStateOf(false) }
    var goldScanMessage by remember { mutableStateOf("برای جست‌وجوی چندزبانه کمپین‌های احتمالی، اسکن را اجرا کن.") }
    val goldUriHandler = LocalUriHandler.current
    val keyAvailable = remember { AiKeyVault.read(context) != null }

    fun runAi(label: String, prompt: String) {
        busy = true
        actionLabel = label
        scope.launch {
            try {
                val key = AiKeyVault.read(context).orEmpty()
                output = FreeAiClient.ask(key, prompt)
            } catch (e: Exception) {
                output = e.message ?: "اجرای هوش مصنوعی ناموفق بود."
            } finally { busy = false; actionLabel = "" }
        }
    }

    Card {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("Gold Free Hunter AI", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("ارزیابی فرصت‌های بدون سرمایه، کمک به حل وظایف مجاز و آماده‌سازی دعوت‌نامه واقعی. کشف خودکار همهٔ کمپین‌های طلا هنوز به فهرست منبع رسمی و APIهای قابل‌دسترسی وابسته است.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!keyAvailable) {
                Text("برای استفاده از هوش مصنوعی، ابتدا کلید OpenRouter را در تب «هوش مصنوعی» ذخیره کن. تا آن زمان فرم‌ها و ابزار ثبت دعوت قابل استفاده‌اند.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
            HorizontalDivider()
            Text("رادار جهانی کمپین‌های احتمالی طلا", fontWeight = FontWeight.SemiBold)
            Text("جست‌وجوی چندزبانه در خبرخوان عمومی انگلیسی، عربی، فارسی، آلمانی و فرانسوی. خروجی فقط سرنخ است و قبل از ثبت‌نام باید منبع رسمی، کشور مجاز و شرط بدون خرید/واریز بررسی شود.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(enabled = !scanningGold, onClick = {
                scope.launch {
                    scanningGold = true; goldScanMessage = "در حال جست‌وجوی منابع عمومی…"
                    try {
                        goldCandidates = GoldCampaignRadar.scan()
                        prefs.edit().putString("campaign_candidates", GoldCampaignRadar.toCache(goldCandidates)).putLong("campaign_scan_time", System.currentTimeMillis()).apply()
                        goldScanMessage = "${goldCandidates.size} سرنخ پیدا شد؛ هیچ‌کدام هنوز تأییدشده محسوب نمی‌شوند."
                    }
                    catch (e: Exception) { goldScanMessage = "خطای جست‌وجو: ${e.message}" }
                    scanningGold = false
                }
            }, modifier = Modifier.fillMaxWidth()) {
                if (scanningGold) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Icon(Icons.Default.Search, null)
                Spacer(Modifier.width(6.dp)); Text("اسکن جهانی کمپین‌های طلا")
            }
            Text(goldScanMessage, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            goldCandidates.forEach { candidate ->
                Card { Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(candidate.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("${candidate.publisher} • ${candidate.language} • ${candidate.published}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(candidate.warning, fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { goldUriHandler.openUri(candidate.url) }) { Text("بررسی منبع") }
                } }
            }
            HorizontalDivider()
            Text("۱. ارزیابی فرصت رایگان", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(value = offerText, onValueChange = { offerText = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp), label = { Text("متن کمپین، لینک یا شرایط دریافت پاداش") })
            Button(enabled = !busy && keyAvailable && offerText.isNotBlank(), onClick = {
                runAi("تحلیل فرصت", GoldFreeHunterRules.opportunityReviewPrompt(offerText))
            }, modifier = Modifier.fillMaxWidth()) { Text(if (busy && actionLabel == "تحلیل فرصت") "در حال تحلیل…" else "تحلیل فرصت با هوش مصنوعی") }
            HorizontalDivider()
            Text("۲. کمک به حل مأموریت", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(value = taskText, onValueChange = { taskText = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp), label = { Text("سؤال، معما یا دستور مأموریت") })
            Button(enabled = !busy && keyAvailable && taskText.isNotBlank(), onClick = {
                runAi("حل مأموریت", GoldFreeHunterRules.taskPrompt(taskText))
            }, modifier = Modifier.fillMaxWidth()) { Text(if (busy && actionLabel == "حل مأموریت") "در حال آماده‌سازی پاسخ…" else "حل / آماده‌سازی با هوش مصنوعی") }
            HorizontalDivider()
            Text("۳. دعوت واقعی و پیگیری", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(value = referralUrl, onValueChange = { referralUrl = it }, modifier = Modifier.fillMaxWidth(), label = { Text("لینک دعوت اختصاصی") })
            var platformExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = platformExpanded, onExpandedChange = { platformExpanded = it }) {
                OutlinedTextField(value = platform, onValueChange = {}, readOnly = true, label = { Text("نوع پلتفرم") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(platformExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                ExposedDropdownMenu(expanded = platformExpanded, onDismissRequest = { platformExpanded = false }) {
                    listOf("عمومی", "برنامه طلا", "صرافی", "کیف پول", "ایردراپ").forEach { DropdownMenuItem(text = { Text(it) }, onClick = { platform = it; platformExpanded = false }) }
                }
            }
            var languageExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = languageExpanded, onExpandedChange = { languageExpanded = it }) {
                OutlinedTextField(value = language, onValueChange = {}, readOnly = true, label = { Text("زبان پیام دعوت") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(languageExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                ExposedDropdownMenu(expanded = languageExpanded, onDismissRequest = { languageExpanded = false }) {
                    listOf("عربی", "فارسی", "انگلیسی", "آلمانی", "ترکی").forEach { DropdownMenuItem(text = { Text(it) }, onClick = { language = it; languageExpanded = false }) }
                }
            }
            Button(enabled = !busy && keyAvailable && referralUrl.isNotBlank(), onClick = {
                runAi("ساخت پیام دعوت", GoldFreeHunterRules.referralPrompt(platform, language, referralUrl))
            }, modifier = Modifier.fillMaxWidth()) { Text(if (busy && actionLabel == "ساخت پیام دعوت") "در حال نوشتن…" else "ساخت پیام دعوت با هوش مصنوعی") }
            OutlinedTextField(value = inviteCount, onValueChange = { inviteCount = it.filter { ch -> ch.isDigit() }.take(7) }, modifier = Modifier.fillMaxWidth(), label = { Text("تعداد دعوت‌های معتبر تأییدشده (دستی)") }, singleLine = true)
            OutlinedButton(onClick = {
                val n = inviteCount.toIntOrNull()?.coerceAtLeast(0) ?: 0
                inviteCount = n.toString()
                prefs.edit().putInt("valid_invites", n).apply()
                output = "تعداد دعوت‌های معتبر ثبت شد: $n. این عدد دستی است و از پلتفرم مستقلاً تأیید نشده است."
            }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره تعداد دعوت‌ها") }
            HorizontalDivider()
            Text("خروجی هوش مصنوعی", fontWeight = FontWeight.SemiBold)
            SelectionContainer { Text(output, fontSize = 13.sp) }
            OutlinedButton(enabled = output.isNotBlank(), onClick = {
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Gold Free Hunter", output))
            }, modifier = Modifier.fillMaxWidth()) { Text("کپی خروجی") }
            Text("ایمنی: برنامه دعوت را خودکار ارسال نمی‌کند و افراد را بدون رضایت اضافه نمی‌کند. CAPTCHA، محدودیت‌های ضدربات، احراز هویت و شرایط انسانی دور زده نمی‌شوند. هیچ پرداخت، claim یا تراکنش خودکار انجام نمی‌شود. نتیجه AI تضمین اعتبار کمپین نیست و باید منبع رسمی بررسی شود.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AccountsScreen(padding: PaddingValues) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("khoshbakhti_accounts", android.content.Context.MODE_PRIVATE) }
    var records by remember { mutableStateOf(prefs.getStringSet("items", emptySet())?.toList() ?: emptyList()) }
    var platform by remember { mutableStateOf("Ureed") }
    var username by remember { mutableStateOf("") }
    var profile by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var showContractInbox by remember { mutableStateOf(false) }
    var contractMarket by remember { mutableStateOf("Upwork") }
    var contractTitle by remember { mutableStateOf("") }
    var contractPay by remember { mutableStateOf("") }
    var contractTerms by remember { mutableStateOf("") }
    var contractItems by remember { mutableStateOf(prefs.getStringSet("contract_items", emptySet())?.toList() ?: emptyList()) }
    val contractScope = rememberCoroutineScope()
    var reviewingContract by remember { mutableStateOf<String?>(null) }
    fun saveContracts(items: List<String>) { contractItems = items; prefs.edit().putStringSet("contract_items", items.toSet()).apply() }
    fun save(items: List<String>) { records = items; prefs.edit().putStringSet("items", items.toSet()).apply() }
    val platforms = listOf("Ureed", "مستقل", "خمسات", "Upwork", "Fiverr", "Freelancer", "PeoplePerHour", "ProZ", "uTest", "UserTesting", "Prolific", "HackerOne", "Bugcrowd", "سایر")
    val uriHandler = LocalUriHandler.current
    val officialMarketLinks = listOf(
        "Upwork" to "https://www.upwork.com/", "Fiverr" to "https://www.fiverr.com/",
        "Freelancer" to "https://www.freelancer.com/", "PeoplePerHour" to "https://www.peopleperhour.com/",
        "ProZ" to "https://www.proz.com/", "Ureed" to "https://ureed.com/",
        "مستقل" to "https://mostaql.com/", "خمسات" to "https://khamsat.com/",
        "uTest" to "https://www.utest.com/signup/", "UserTesting" to "https://www.usertesting.com/get-paid-to-test",
        "Prolific" to "https://www.prolific.com/participants", "HackerOne" to "https://www.hackerone.com/",
        "Bugcrowd" to "https://www.bugcrowd.com/"
    )
    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("اتصال حساب بازارهای کار", fontSize = 26.sp, fontWeight = FontWeight.Bold); Text("این نسخه میان‌بر ورود رسمی و دفتر ثبت حساب‌ها را فراهم می‌کند؛ هنوز هیچ اتصال API/OAuth یا دسترسی خودکار به حساب‌ها برقرار نشده است. برای اتصال واقعی، هر پلتفرم باید مجوز توسعه‌دهنده و شناسه برنامه مخصوص خوشبختی را صادر کند.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
        item { Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("صندوق قراردادها و امضا", fontWeight = FontWeight.Bold); Text("پیشنهادها و کارهایی که پیش از شروع به بررسی یا امضای قرارداد نیاز دارند", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Badge { Text(contractItems.size.toString()) }
            }
            Button(onClick = { showContractInbox = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Description, null); Spacer(Modifier.width(8.dp)); Text("باز کردن پنجره قراردادها") }
        } } }
        item { Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ورود به وب‌سایت رسمی بازارها", fontWeight = FontWeight.Bold)
            officialMarketLinks.forEach { (name, url) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name, modifier = Modifier.weight(1f))
                    TextButton(onClick = { runCatching { uriHandler.openUri(url) } }) { Text("ورود / ثبت‌نام") }
                }
            }
            Text("باز شدن وب‌سایت فقط ورود در مرورگر است و به معنی اتصال حساب به خوشبختی نیست. رمز و کد تأیید را فقط در سایت رسمی وارد کن.", color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
        } } }
        item { Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("وضعیت اتصال رسمی API", fontWeight = FontWeight.Bold)
            Text("Upwork: نیازمند API key و تأیید صلاحیت حساب توسعه‌دهنده")
            Text("Fiverr: نیازمند تأیید درخواست API و client_id/client_secret")
            Text("سایر بازارها: بررسی جداگانه مستندات و مجوز هر ارائه‌دهنده لازم است")
            Text("هیچ حسابی در این نسخه به‌عنوان متصل علامت‌گذاری نمی‌شود مگر پس از OAuth موفق و اعتبارسنجی توکن.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        } } }
        item { Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Atomic Wallet — امضای امن", fontWeight = FontWeight.Bold)
            Text("خوشبختی نباید عبارت بازیابی یا کلید خصوصی را دریافت کند. امضای تراکنش خودکارِ بدون تأیید در این نسخه قابل پیاده‌سازی امن و تأییدشده نیست.")
            Text("روش امن فعلی: درخواست تراکنش را در DApp رسمی باز کن، شبکه/مقصد/مقدار/کارمزد را داخل Atomic بررسی و خودت تأیید کن؛ سپس TXID را در سوابق ثبت کن.", fontSize = 12.sp)
            TextButton(onClick = { runCatching { uriHandler.openUri("https://atomicwallet.io/dapps") } }) { Text("بازکردن DAppهای Atomic Wallet") }
        } } }
        item { Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("افزودن حساب", fontWeight = FontWeight.Bold)
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(value = platform, onValueChange = {}, readOnly = true, label = { Text("بازار / پلتفرم") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) { platforms.forEach { item -> DropdownMenuItem(text = { Text(item) }, onClick = { platform = item; expanded = false }) } }
            }
            OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(), label = { Text("نام کاربری یا ایمیل (بدون رمز)" ) }, singleLine = true)
            OutlinedTextField(profile, { profile = it }, Modifier.fillMaxWidth(), label = { Text("لینک پروفایل (اختیاری)") }, singleLine = true)
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("یادداشت / وضعیت حساب") }, singleLine = true)
            Button(onClick = { if (username.isNotBlank()) { save(records + listOf(platform, username, profile, note).joinToString("\u001F")); username = ""; profile = ""; note = "" } }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("ذخیره حساب") }
            Text("رمز عبور، کد یک‌بارمصرف و اطلاعات ورود را در این قسمت ذخیره نکن.", color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
        } } }
        if (records.isEmpty()) item { Text("هنوز حسابی ثبت نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(records) { record ->
            val parts = record.split("\u001F")
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(parts.getOrElse(0) { "پلتفرم" }, fontWeight = FontWeight.Bold)
                Text(parts.getOrElse(1) { "" })
                if (parts.getOrElse(2) { "" }.isNotBlank()) Text(parts[2], color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                if (parts.getOrElse(3) { "" }.isNotBlank()) Text(parts[3], fontSize = 12.sp)
                TextButton(onClick = { save(records - record) }) { Text("حذف") }
            } }
        }
    }
    if (showContractInbox) {
        AlertDialog(
            onDismissRequest = { showContractInbox = false },
            title = { Text("صندوق کارهای نیازمند قرارداد") },
            text = {
                Column(Modifier.heightIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("هوش مصنوعی متن قرارداد را از نظر ریسک بررسی می‌کند. این تحلیل به‌تنهایی اصالت قرارداد یا وضعیت واقعی آن در بازار را تأیید نمی‌کند و هیچ قراردادی خودکار پذیرفته یا امضا نمی‌شود.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("ثبت پیشنهاد یا کار جدید", fontWeight = FontWeight.Bold)
                    var expandedContractMarket by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = expandedContractMarket, onExpandedChange = { expandedContractMarket = it }) {
                        OutlinedTextField(value = contractMarket, onValueChange = {}, readOnly = true, label = { Text("بازار کار") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandedContractMarket) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                        ExposedDropdownMenu(expanded = expandedContractMarket, onDismissRequest = { expandedContractMarket = false }) { platforms.forEach { m -> DropdownMenuItem(text = { Text(m) }, onClick = { contractMarket = m; expandedContractMarket = false }) } }
                    }
                    OutlinedTextField(contractTitle, { contractTitle = it }, Modifier.fillMaxWidth(), label = { Text("عنوان پروژه یا قرارداد") }, singleLine = true)
                    OutlinedTextField(contractPay, { contractPay = it }, Modifier.fillMaxWidth(), label = { Text("مبلغ پیشنهادی و واحد پول") }, singleLine = true)
                    OutlinedTextField(contractTerms, { contractTerms = it }, Modifier.fillMaxWidth(), label = { Text("شرایط مهم / مهلت / توضیحات") }, minLines = 2)
                    Button(onClick = { if (contractTitle.isNotBlank()) { saveContracts(contractItems + listOf(contractMarket, contractTitle, contractPay, contractTerms, "در انتظار بررسی").joinToString("\u001F")); contractTitle = ""; contractPay = ""; contractTerms = "" } }, modifier = Modifier.fillMaxWidth()) { Text("ثبت در صندوق قراردادها") }
                    Divider()
                    Text("فهرست قراردادها", fontWeight = FontWeight.Bold)
                    if (contractItems.isEmpty()) Text("هنوز قراردادی ثبت نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    contractItems.forEach { item ->
                        val f = item.split("\u001F")
                        Card { Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(f.getOrElse(1) { "پروژه" }, fontWeight = FontWeight.Bold)
                            Text("بازار: ${f.getOrElse(0) { "" }}")
                            if (f.getOrElse(2) { "" }.isNotBlank()) Text("مبلغ: ${f[2]}")
                            if (f.getOrElse(3) { "" }.isNotBlank()) Text("شرایط: ${f[3]}")
                            Text("وضعیت: ${f.getOrElse(4) { "در انتظار بررسی" }}", color = MaterialTheme.colorScheme.primary)
                            if (f.getOrElse(5) { "" }.isNotBlank()) {
                                Text("گزارش هوش مصنوعی:", fontWeight = FontWeight.SemiBold)
                                SelectionContainer { Text(f[5], fontSize = 12.sp) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(enabled = reviewingContract != item, onClick = {
                                    reviewingContract = item
                                    contractScope.launch {
                                        try {
                                            val result = ContractAiVerifier.review(context, f.getOrElse(0) { "" }, f.getOrElse(1) { "" }, f.getOrElse(2) { "" }, f.getOrElse(3) { "" })
                                            val updated = f.take(5).plus(result.report).joinToString("\u001F")
                                            saveContracts(contractItems.map { if (it == item) updated else it })
                                            IncomeNotificationCenter.show(context, "بررسی قرارداد با هوش مصنوعی", result.status, IncomeNotificationType.CONTRACT_REVIEW)
                                        } catch (e: Exception) {
                                            IncomeNotificationCenter.show(context, "خطا در بررسی قرارداد", e.message ?: "بررسی انجام نشد", IncomeNotificationType.CONTRACT_REVIEW)
                                        } finally { reviewingContract = null }
                                    }
                                }) { Text(if (reviewingContract == item) "در حال بررسی…" else "بررسی با هوش مصنوعی") }
                                TextButton(onClick = { saveContracts(contractItems - item) }) { Text("حذف") }
                            }
                            val link = officialMarketLinks.firstOrNull { it.first == f.getOrElse(0) { "" } }?.second
                            if (link != null) TextButton(onClick = { runCatching { uriHandler.openUri(link) } }) { Text("باز کردن صفحه رسمی برای مطالعه و امضا") }
                        } }
                    }
                    Text("پیش از امضا: مبلغ و ارز، شرح دقیق کار، زمان تحویل، تعداد اصلاحات، مالکیت فایل‌ها، کارمزد و روش پرداخت، فسخ و حل اختلاف را بررسی کن. اگر بندی مبهم است، امضا نکن تا روشن شود.", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = { TextButton(onClick = { showContractInbox = false }) { Text("بستن") } }
        )
    }
}

@Composable
private fun WalletAddressesScreen(padding: PaddingValues) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("khoshbakhti_wallet_addresses", android.content.Context.MODE_PRIVATE) }
    var records by remember { mutableStateOf(prefs.getStringSet("items", emptySet())?.toList() ?: emptyList()) }
    var network by remember { mutableStateOf("TRC20 (Tron)") }
    var currency by remember { mutableStateOf("USDT") }
    var address by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    val networks = listOf("TRC20 (Tron)", "ERC20 (Ethereum)", "BEP20 (BNB Smart Chain)", "Polygon", "Bitcoin", "Solana", "TON", "سایر")
    fun save(items: List<String>) { records = items; prefs.edit().putStringSet("items", items.toSet()).apply() }
    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("آدرس‌های رمزارز و تتر", fontSize = 26.sp, fontWeight = FontWeight.Bold); Text("چند آدرس دریافت برای ارزها و شبکه‌های مختلف ثبت کن. شبکه انتخابی باید دقیقاً با شبکه برداشت فرستنده یکسان باشد.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
        item { Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ثبت آدرس جدید", fontWeight = FontWeight.Bold)
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(value = network, onValueChange = {}, readOnly = true, label = { Text("شبکه") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) { networks.forEach { item -> DropdownMenuItem(text = { Text(item) }, onClick = { network = item; expanded = false }) } }
            }
            OutlinedTextField(currency, { currency = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(12) }, Modifier.fillMaxWidth(), label = { Text("ارز (مثلاً USDT، BTC، ETH)") }, singleLine = true)
            OutlinedTextField(address, { address = it.trim() }, Modifier.fillMaxWidth(), label = { Text("آدرس عمومی دریافت") }, minLines = 2)
            OutlinedTextField(label, { label = it }, Modifier.fillMaxWidth(), label = { Text("نام دلخواه (مثلاً Atomic Wallet)") }, singleLine = true)
            Button(onClick = { if (address.isNotBlank() && currency.isNotBlank()) { save(records + listOf(network, currency, address, label).joinToString("\u001F")); address = ""; label = "" } }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("ذخیره آدرس") }
            Text("فقط آدرس عمومی. عبارت بازیابی، کلید خصوصی یا کلید API برداشت را وارد نکن.", color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
        } } }
        if (records.isEmpty()) item { Text("هنوز آدرسی ثبت نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(records) { record ->
            val parts = record.split("\u001F")
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${parts.getOrElse(1) { "" }} • ${parts.getOrElse(0) { "" }}", fontWeight = FontWeight.Bold)
                Text(parts.getOrElse(3) { "" }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Text(parts.getOrElse(2) { "" }, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { val clip = android.content.ClipData.newPlainText("wallet address", parts.getOrElse(2) { "" }); (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(clip) }) { Text("کپی آدرس") }
                    TextButton(onClick = { save(records - record) }) { Text("حذف") }
                }
            } }
        }
    }
}

@Composable
private fun HomeScreen(padding: PaddingValues, onRadar: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val ledger = remember { IncomeLedger(context) }
    val recordedUsdt = remember { ledger.all().filter { it.currency.equals("USDT", true) }.sumOf { it.net } }
    val recordedEntries = remember { ledger.all().size }
    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("خوشبختی ۵.۰", fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text("سامانه رصد فرصت‌ها و دارایی‌های دیجیتال", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("خالص ثبت‌شده", String.format(Locale.US, "%.4f USDT", recordedUsdt), Modifier.weight(1f))
                StatCard("موارد دفترکل", recordedEntries.toString(), Modifier.weight(1f))
            }
        }
        item {
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("وضعیت دستیار", fontWeight = FontWeight.Bold)
                    Text("پایش قیمت طلا، جست‌وجوی بازارهای DEX، خواندن موجودی EVM و دفترکل درآمد محلی در دسترس‌اند. وضعیت هر ماژول در بخش مربوط نمایش داده می‌شود.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onRadar, modifier = Modifier.fillMaxWidth()) { Text("رفتن به Crypto Radar") }
                }
            }
        }
        item { Text("بخش‌های اصلی", fontWeight = FontWeight.Bold) }
        item { FeatureRow(Icons.Default.Search, "Crypto Radar", "رصد اطلاعات عمومی شبکه‌ها و قراردادها") }
        item { FeatureRow(Icons.Default.CurrencyExchange, "Gold & Pool Radar", "قیمت لحظه‌ای طلا و جست‌وجوی استخرهای معاملاتی") }
        item { FeatureRow(Icons.Default.Work, "موتور کار و درآمد", "پیگیری منابع کار، ارزیابی ریسک و ثبت دریافتی‌ها") }
        item { FeatureRow(Icons.Default.Security, "امنیت کیف پول", "بدون دریافت عبارت بازیابی یا کلید خصوصی") }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) { Column(Modifier.padding(14.dp)) {
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    } }
}

@Composable
private fun FeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, desc: String) {
    Card { Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(12.dp))
        Column { Text(title, fontWeight = FontWeight.SemiBold); Text(desc, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
    } }
}


@Composable
private fun RadarScreen(padding: PaddingValues, enabled: Boolean, onEnabled: (Boolean) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var rpcUrl by remember { mutableStateOf("https://cloudflare-eth.com") }
    var lookback by remember { mutableStateOf("500") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("آماده اسکن؛ این ابزار فقط رخدادهای عمومی توکن‌های EVM را می‌خواند.") }
    var report by remember { mutableStateOf<ScanReport?>(null) }

    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Crypto Radar | خوشبختی", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("نسخه آزمایشی فقط‌خواندنی برای شناسایی رویدادهای توکن‌سوزی در شبکه‌های سازگار با EVM.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { CryptoFreeHunterSection() }
        item {
            Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اتصال RPC شبکه", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = rpcUrl, onValueChange = { rpcUrl = it },
                    modifier = Modifier.fillMaxWidth(), label = { Text("آدرس HTTPS RPC") }, singleLine = true
                )
                OutlinedTextField(
                    value = lookback, onValueChange = { lookback = it.filter(Char::isDigit).take(4) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("تعداد بلاک اخیر (۱ تا ۲۰۰۰)") }, singleLine = true
                )
                Button(
                    enabled = !busy,
                    onClick = {
                        val count = lookback.toIntOrNull() ?: 500
                        busy = true
                        status = "در حال اتصال و خواندن رخدادها..."
                        scope.launch {
                            try {
                                report = EvmBurnScanner().scanRecentBurnEvents(rpcUrl.trim(), count)
                                val r = report!!
                                status = "اسکن تمام شد؛ ${r.events.size} رویداد ارسال توکن به آدرس‌های سوخت در بلاک‌های ${r.fromBlock} تا ${r.toBlock} پیدا شد."
                            } catch (e: Exception) {
                                status = "اسکن ناموفق: ${e.message ?: "خطای ناشناخته"}"
                            } finally {
                                busy = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Default.Search, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (busy) "در حال اسکن..." else "شروع اسکن")
                }
                Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            } }
        }
        report?.let { r ->
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("آخرین بلاک", r.latestBlock.toString(), Modifier.weight(1f))
                    StatCard("رویدادهای یافت‌شده", r.events.size.toString(), Modifier.weight(1f))
                }
            }
            items(r.events.take(100)) { event ->
                Card { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("قرارداد توکن: ${event.tokenContract}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("مقصد سوخت: ${event.destination}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("بلاک: ${event.blockNumber}", fontSize = 11.sp)
                    Text("TX: ${event.transactionHash}", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                } }
            }
            if (r.events.size > 100) item { Text("برای جلوگیری از شلوغی، فقط ۱۰۰ نتیجه اول نمایش داده شده است.") }
        }
        item {
            Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("محدودیت و ایمنی", fontWeight = FontWeight.Bold)
                Text("این نسخه فقط رویدادهای استاندارد ERC-20 با مقصد آدرس صفر یا آدرس معروف dead را در بازه اخیر می‌خواند. نتیجه اسکن، فهرست دارایی قابل برداشت نیست؛ توکن ارسال‌شده به آدرس سوخت معمولاً غیرقابل‌بازیابی است. هیچ انتقال، برداشت یا سواپی انجام نمی‌شود.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("برای شبکه‌های دیگر باید RPC جداگانه و آداپتور اختصاصی اضافه شود. اسکن همه ارزها یا همه صرافی‌ها از یک RPC ممکن نیست.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
    }
}


@Composable
private fun MarketsScreen(padding: PaddingValues) {
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val client = remember { MarketDataClient() }
    var gold by remember { mutableStateOf<GoldSpot?>(null) }
    var localGold by remember { mutableStateOf<CountryGoldQuote?>(null) }
    var query by remember { mutableStateOf("PAXG") }
    var pairs by remember { mutableStateOf<List<DexPair>>(emptyList()) }
    var loadingGold by remember { mutableStateOf(false) }
    var loadingLocal by remember { mutableStateOf(false) }
    var loadingPairs by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("کشور را انتخاب کن و قیمت بازار محلی را دریافت کن.") }
    val countries = listOf(
        "کویت" to "KWT", "امارات متحده عربی – دبی" to "ARE", "عمان" to "OMN",
        "عربستان سعودی" to "SAU", "قطر" to "QAT", "بحرین" to "BHR",
        "عراق" to "IRQ", "مصر" to "EGY", "اردن" to "JOR", "لبنان" to "LBN",
        "ترکیه" to "TUR", "ایران" to "IRN", "آلمان" to "DEU", "بریتانیا" to "GBR",
        "آمریکا" to "USA", "هند" to "IND", "چین" to "CHN", "ژاپن" to "JPN",
        "سوئیس" to "CHE", "فرانسه" to "FRA", "کانادا" to "CAN", "استرالیا" to "AUS",
        "پاکستان" to "PAK", "ترکیه" to "TUR", "مراکش" to "MAR", "الجزایر" to "DZA",
        "تونس" to "TUN", "لیبی" to "LBY", "یمن" to "YEM", "سودان" to "SDN"
    ).distinctBy { it.second }
    var selectedCountry by remember { mutableStateOf(countries.first()) }
    var activeIso3 by remember { mutableStateOf(countries.first().second) }
    var countryExpanded by remember { mutableStateOf(false) }
    var customIso3 by remember { mutableStateOf("") }

    fun loadGold() {
        loadingGold = true
        scope.launch {
            try {
                gold = client.goldSpot("USD")
                status = "قیمت جهانی اونس به‌روزرسانی شد."
            } catch (e: Exception) {
                status = "دریافت قیمت جهانی ناموفق بود: ${e.message ?: "خطای نامشخص"}"
            } finally { loadingGold = false }
        }
    }
    fun loadLocalGold(code: String = selectedCountry.second) {
        loadingLocal = true
        scope.launch {
            try {
                localGold = client.countryGold(code)
                status = "قیمت بازار محلی ${localGold?.country} دریافت شد."
            } catch (e: Exception) {
                status = "قیمت این کشور دریافت نشد: ${e.message ?: "خطای نامشخص"}"
            } finally { loadingLocal = false }
        }
    }
    fun searchPools(term: String = query) {
        loadingPairs = true
        scope.launch {
            try {
                pairs = client.searchDex(term)
                status = "${pairs.size} جفت‌ارز از بازارهای عمومی پیدا شد؛ نتایج بر اساس نقدینگی مرتب شده‌اند."
            } catch (e: Exception) {
                status = "جست‌وجوی بازار ناموفق بود: ${e.message ?: "خطای نامشخص"}"
            } finally { loadingPairs = false }
        }
    }

    LaunchedEffect(activeIso3) {
        loadGold()
        loadLocalGold(activeIso3)
        while (true) {
            kotlinx.coroutines.delay(60_000)
            loadGold()
            loadLocalGold(activeIso3)
        }
    }

    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Gold – رادار جهانی طلا", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("پایش قیمت جهانی و قیمت خرده‌فروشی محلی در کشورهای مختلف، با پوشش ویژه کشورهای شورای همکاری خلیج فارس.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("قیمت جهانی طلا", fontWeight = FontWeight.Bold)
                if (gold != null) {
                    val g = gold!!
                    Text("${NumberFormat.getCurrencyInstance(Locale.US).format(g.price)} / اونس تروا", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("هر گرم ۲۴ عیار: ${NumberFormat.getCurrencyInstance(Locale.US).format(g.price / 31.1034768)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("آخرین به‌روزرسانی: ${g.updatedAt}", fontSize = 11.sp)
                } else Text("هنوز قیمتی دریافت نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = { loadGold() }, enabled = !loadingGold, modifier = Modifier.fillMaxWidth()) {
                    if (loadingGold) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Icon(Icons.Default.Refresh, null)
                    Spacer(Modifier.width(8.dp)); Text("دریافت قیمت جهانی")
                }
            } }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("قیمت طلا در کشورها و بازارهای عربی", fontWeight = FontWeight.Bold)
                ExposedDropdownMenuBox(expanded = countryExpanded, onExpandedChange = { countryExpanded = it }) {
                    OutlinedTextField(value = "${selectedCountry.first} (${selectedCountry.second})", onValueChange = {}, readOnly = true,
                        label = { Text("انتخاب کشور") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(countryExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = countryExpanded, onDismissRequest = { countryExpanded = false }) {
                        countries.forEach { c -> DropdownMenuItem(text = { Text("${c.first} (${c.second})") }, onClick = { selectedCountry = c; activeIso3 = c.second; countryExpanded = false }) }
                    }
                }
                OutlinedTextField(value = customIso3, onValueChange = { customIso3 = it.uppercase().filter { ch -> ch in 'A'..'Z' }.take(3) },
                    label = { Text("کد ISO سه‌حرفی کشور دیگر (اختیاری)") }, placeholder = { Text("مثلاً KWT یا ARE") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(onClick = { activeIso3 = customIso3.ifBlank { selectedCountry.second } }, enabled = !loadingLocal, modifier = Modifier.fillMaxWidth()) {
                    if (loadingLocal) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Icon(Icons.Default.Public, null)
                    Spacer(Modifier.width(8.dp)); Text("دریافت قیمت محلی")
                }
                localGold?.let { q ->
                    val fmt = NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 3 }
                    Text("${q.country} • ${q.currency} • ${q.iso3}", fontWeight = FontWeight.Bold)
                    Text("۲۴ عیار – قیمت مبنای Spot: ${fmt.format(q.spotPerGram24k)} ${q.currency} / گرم")
                    Text("۲۴ عیار – قیمت تخمینی بازار: ${fmt.format(q.marketPerGram24k)} ${q.currency} / گرم", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    q.marketPerGram22k?.let { Text("۲۲ عیار – قیمت تخمینی بازار: ${fmt.format(it)} ${q.currency} / گرم") }
                    q.bankPerGram24k?.let { Text("قیمت بانکی اعلام‌شده: ${fmt.format(it)} ${q.currency} / گرم") }
                    q.markupPct?.let { Text("اختلاف بازار با Spot: ${fmt.format(it)}٪") }
                    Text("عوارض: ${q.dutyPct?.let { fmt.format(it) + "%" } ?: "نامشخص"} • مالیات: ${q.vatPct?.let { fmt.format(it) + "%" } ?: "نامشخص"}", fontSize = 12.sp)
                    Text("زمان داده: ${q.updatedAt} ${if (q.stale) "• داده قدیمی/ذخیره‌شده" else "• داده تازه طبق منبع"}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("قیمت خرده‌فروشی تخمینی است و اجرت ساخت، برند، فروشنده و هزینه معامله ممکن است متفاوت باشد.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { uriHandler.openUri("https://goldprice.earth") }) { Text("منبع قیمت: GoldPrice.Earth") }
                }
                Text("برای پوشش کشورهای بیشتر، کد ISO سه‌حرفی هر کشور را وارد کن؛ سرویس اعلام کرده داده محلی ۱۹۹ کشور را ارائه می‌دهد. پشتیبانی هر کشور و تازگی داده در زمان درخواست کنترل می‌شود.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("طلای دیجیتال و استخرهای نقدینگی", fontWeight = FontWeight.Bold)
                Text("نماد پیشنهادی برای شروع: PAXG یا XAUT؛ همچنین می‌توانید نماد یا آدرس قرارداد را جست‌وجو کنید.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), label = { Text("نماد یا آدرس قرارداد") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { searchPools("PAXG") }, enabled = !loadingPairs, modifier = Modifier.weight(1f)) { Text("PAXG") }
                    Button(onClick = { searchPools("XAUT") }, enabled = !loadingPairs, modifier = Modifier.weight(1f)) { Text("XAUT") }
                    OutlinedButton(onClick = { searchPools() }, enabled = !loadingPairs, modifier = Modifier.weight(1f)) { Text("جست‌وجو") }
                }
            } }
        }
        item { GoldFreeHunterSection() }
        item { Text(status, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(pairs) { pair ->
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${pair.baseSymbol}/${pair.quoteSymbol}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("${pair.baseName} • ${pair.chain} • ${pair.dex}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("قیمت تقریبی: ${pair.priceUsd?.let { NumberFormat.getCurrencyInstance(Locale.US).format(it) } ?: "نامشخص"}")
                Text("نقدینگی: ${NumberFormat.getCurrencyInstance(Locale.US).format(pair.liquidityUsd)}  |  حجم ۲۴ساعته: ${NumberFormat.getCurrencyInstance(Locale.US).format(pair.volume24hUsd)}", fontSize = 12.sp)
                pair.priceChange24h?.let { Text("تغییر ۲۴ساعته: ${String.format(Locale.US, "%.2f", it)}%", fontSize = 12.sp) }
                if (pair.url.startsWith("https://")) TextButton(onClick = { uriHandler.openUri(pair.url) }) { Text("مشاهده جفت‌ارز در DexScreener") }
            } }
        }
        item {
            Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("محدودیت‌ها و ایمنی", fontWeight = FontWeight.Bold)
                Text("قیمت‌ها اطلاعاتی و تخمینی‌اند، نه قیمت قطعی معامله. قیمت محلی شامل اجرت جواهرسازی و تفاوت فروشنده نیست. داده stale به‌عنوان زنده نمایش داده نمی‌شود. اطلاعات استخر توکن، اثبات ذخایر یا امکان بازخرید را تضمین نمی‌کند؛ هیچ خرید، فروش، سواپ یا انتقالی انجام نمی‌شود.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
    }
}

@Composable
private fun IncomeScreen(padding: PaddingValues) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val uriHandler = LocalUriHandler.current
    val ledger = remember { IncomeLedger(context) }
    var entries by remember { mutableStateOf(ledger.all()) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("فریلنسری") }
    var gross by remember { mutableStateOf("") }
    var fee by remember { mutableStateOf("0") }
    var currency by remember { mutableStateOf("USDT") }
    var txHash by remember { mutableStateOf("") }
    var calcGross by remember { mutableStateOf("100") }
    var calcNetwork by remember { mutableStateOf("1") }
    var calcBridge by remember { mutableStateOf("0") }
    var calcSwap by remember { mutableStateOf("0") }
    var calcSlippage by remember { mutableStateOf("0") }
    var message by remember { mutableStateOf("ثبت‌ها فقط روی همین دستگاه ذخیره می‌شوند؛ ثبت دستی به معنی تأیید تراکنش نیست.") }
    var sourceOfficial by remember { mutableStateOf(false) }
    var escrowFunded by remember { mutableStateOf(false) }
    var asksUpfront by remember { mutableStateOf(false) }
    var asksSeed by remember { mutableStateOf(false) }
    var promisesHuge by remember { mutableStateOf(false) }
    var contractVerified by remember { mutableStateOf(false) }
    var hasLiquidity by remember { mutableStateOf(false) }
    val risk = OpportunityRiskEngine.assess(sourceOfficial, escrowFunded, asksUpfront, asksSeed, promisesHuge, contractVerified, hasLiquidity)
    val totalNet = entries.filter { it.currency.equals("USDT", true) }.sumOf { it.net }
    val totalFees = entries.filter { it.currency.equals("USDT", true) }.sumOf { it.fee }

    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("موتور درآمد و دفترکل", fontSize = 26.sp, fontWeight = FontWeight.Bold) }
        item { Text("فرصت‌های کاری، پاداش‌ها و دریافتی‌ها را پیگیری کن؛ هیچ درآمدی تا زمان تأیید پرداخت قطعی نیست.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("خالص ثبت‌شده USDT", String.format(Locale.US, "%.4f", totalNet), Modifier.weight(1f))
                StatCard("کارمزد ثبت‌شده", String.format(Locale.US, "%.4f", totalFees), Modifier.weight(1f))
            }
        }
        item {
            Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ثبت درآمد یا پرداخت", fontWeight = FontWeight.Bold)
                OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("عنوان کار / پاداش") }, singleLine = true)
                OutlinedTextField(category, { category = it }, Modifier.fillMaxWidth(), label = { Text("دسته‌بندی") }, singleLine = true)
                OutlinedTextField(gross, { gross = it.filter { c -> c.isDigit() || c == '.' }.take(18) }, Modifier.fillMaxWidth(), label = { Text("مبلغ ناخالص") }, singleLine = true)
                OutlinedTextField(fee, { fee = it.filter { c -> c.isDigit() || c == '.' }.take(18) }, Modifier.fillMaxWidth(), label = { Text("کارمزد شبکه/سواپ/پل") }, singleLine = true)
                OutlinedTextField(currency, { currency = it.uppercase().filter(Char::isLetter).take(8) }, Modifier.fillMaxWidth(), label = { Text("واحد (مثلاً USDT)") }, singleLine = true)
                OutlinedTextField(txHash, { txHash = it.trim() }, Modifier.fillMaxWidth(), label = { Text("TXID (اختیاری)") }, singleLine = true)
                val g = gross.toDoubleOrNull(); val f = fee.toDoubleOrNull()
                if (g != null && f != null && g >= 0 && f >= 0) {
                    Text("خالص محاسبه‌شده: ${String.format(Locale.US, "%.8f", g - f)} $currency", fontWeight = FontWeight.SemiBold)
                }
                Button(onClick = {
                    val amount = gross.toDoubleOrNull(); val costs = fee.toDoubleOrNull()
                    if (title.isBlank() || amount == null || costs == null || amount < 0 || costs < 0 || costs > amount || currency.isBlank()) {
                        message = "اطلاعات نامعتبر است؛ مبلغ و کارمزد را بررسی کن (کارمزد نباید از مبلغ بیشتر باشد)."
                    } else {
                        ledger.add(IncomeEntry(title = title.trim(), category = category.trim(), gross = amount, fee = costs, currency = currency, txHash = txHash))
                        entries = ledger.all(); title = ""; gross = ""; fee = "0"; txHash = ""
                        message = "مورد در دفترکل محلی ثبت شد؛ وضعیت پرداخت هنوز مستقل تأیید نشده است."
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره در دفترکل") }
                Text(message, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
        item {
            Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("ماشین‌حساب سود خالص", fontWeight = FontWeight.Bold)
                Text("همه هزینه‌ها را به یک واحد پولی وارد کن.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(calcGross, { calcGross = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.fillMaxWidth(), label = { Text("پاداش / درآمد ناخالص") }, singleLine = true)
                OutlinedTextField(calcNetwork, { calcNetwork = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.fillMaxWidth(), label = { Text("کارمزد شبکه") }, singleLine = true)
                OutlinedTextField(calcBridge, { calcBridge = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.fillMaxWidth(), label = { Text("کارمزد پل") }, singleLine = true)
                OutlinedTextField(calcSwap, { calcSwap = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.fillMaxWidth(), label = { Text("کارمزد سواپ") }, singleLine = true)
                OutlinedTextField(calcSlippage, { calcSlippage = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.fillMaxWidth(), label = { Text("هزینه لغزش قیمت (مبلغ، نه درصد)") }, singleLine = true)
                val values = listOf(calcGross, calcNetwork, calcBridge, calcSwap, calcSlippage).map { it.toDoubleOrNull() }
                if (values.all { it != null && it >= 0.0 }) {
                    val net = ProfitCalculator.net(values[0]!!, values[1]!!, values[2]!!, values[3]!!, values[4]!!)
                    Text("سود خالص تخمینی: ${String.format(Locale.US, "%.8f", net)}", fontWeight = FontWeight.Bold, color = if (net >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                } else Text("مقادیر نامعتبر است؛ فقط اعداد مثبت وارد کن.", color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
            } }
        }
        item {
            Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("ارزیابی ریسک فرصت", fontWeight = FontWeight.Bold)
                Text("قبل از انجام هر مأموریت یا اتصال کیف پول، این موارد را بررسی کن. امتیاز، غربالگری اولیه است نه ممیزی امنیتی.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                RiskSwitch("منبع از وب‌سایت رسمی پروژه است", sourceOfficial) { sourceOfficial = it }
                RiskSwitch("پول امانی واقعاً تأمین و قابل مشاهده است", escrowFunded) { escrowFunded = it }
                RiskSwitch("برای دریافت پاداش پول اولیه می‌خواهد", asksUpfront) { asksUpfront = it }
                RiskSwitch("عبارت بازیابی یا کلید خصوصی می‌خواهد", asksSeed) { asksSeed = it }
                RiskSwitch("سود بالا و تضمینی وعده می‌دهد", promisesHuge) { promisesHuge = it }
                RiskSwitch("قرارداد هوشمند/قوانین فنی بررسی شده", contractVerified) { contractVerified = it }
                RiskSwitch("نقدشوندگی واقعی قابل مشاهده است", hasLiquidity) { hasLiquidity = it }
                Text("امتیاز ریسک: ${risk.score}/100 • ${risk.grade}", fontWeight = FontWeight.Bold, color = if (risk.score >= 60) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                risk.reasons.forEach { Text("• $it", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (asksSeed || asksUpfront) Text("این فرصت را رد کن؛ خوشبختی آن را پرخطر/مسدود علامت می‌زند.", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            } }
        }
        item { Text("فرصت‌یاب و منابع کاری", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        items(OpportunitySources.all) { source ->
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(source.title, fontWeight = FontWeight.Bold)
                Text(source.kind, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                Text(source.note, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { uriHandler.openUri(source.url) }) { Text("باز کردن منبع رسمی") }
            } }
        }
        item { Text("دفترکل دریافتی‌ها", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        if (entries.isEmpty()) item { Text("هنوز موردی ثبت نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(entries, key = { it.id }) { entry ->
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(entry.title, fontWeight = FontWeight.Bold)
                Text("${entry.category} • ${entry.createdAt}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("ناخالص: ${entry.gross} ${entry.currency} | کارمزد: ${entry.fee} | خالص: ${entry.net}", fontSize = 12.sp)
                if (entry.txHash.isNotBlank()) Text("TXID: ${entry.txHash}", fontSize = 10.sp)
                Text("ثبت محلی؛ وضعیت بلاک‌چین/پرداخت تأیید نشده", fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { ledger.delete(entry.id); entries = ledger.all() }) { Text("حذف از دفترکل") }
            } }
        }
        item {
            Card { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("قواعد امنیتی", fontWeight = FontWeight.Bold)
                Text("خوشبختی هیچ‌وقت عبارت بازیابی، کلید خصوصی یا دسترسی برداشت صرافی نمی‌خواهد. درخواست پرداخت اولیه برای گرفتن جایزه، لینک اتصال کیف پول ناشناس یا امضای نامفهوم را رد کن. منابع بالا فقط نقطه شروع بررسی‌اند و به معنی تضمین کار یا پاداش نیستند.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
    }
}

@Composable
private fun RiskSwitch(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontSize = 12.sp)
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun SettingsScreen(
    padding: PaddingValues,
    autoMonitor: Boolean, onAutoMonitor: (Boolean) -> Unit,
    address: String, onAddress: (String) -> Unit,
    rpcUrl: String, onRpcUrl: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var walletStatus by remember { mutableStateOf("برای بررسی موجودی، آدرس عمومی و RPC شبکه را وارد کنید.") }
    var nativeBalance by remember { mutableStateOf<NativeBalance?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val settingsPrefs = remember(context) {
        context.getSharedPreferences("khoshbakhti_settings", android.content.Context.MODE_PRIVATE)
    }
    var tokenContract by remember { mutableStateOf(settingsPrefs.getString("watch_token_contract", "") ?: "") }
    var nativeSymbol by remember { mutableStateOf(settingsPrefs.getString("native_symbol", "ETH") ?: "ETH") }
    var tokenBalance by remember { mutableStateOf<TokenBalance?>(null) }
    var tokenChecking by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("تنظیمات", fontSize = 26.sp, fontWeight = FontWeight.Bold) }
        item {
            Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("مدیریت تفکیکی اعلان‌ها", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("هر نوع اعلان را جداگانه روشن یا خاموش کن. تنظیم هر مورد ذخیره می‌شود و روی اعلان‌های دیگر اثری ندارد.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                IncomeNotificationType.values().forEach { type ->
                    var enabled by remember(type) { mutableStateOf(IncomeNotificationCenter.isEnabled(context, type)) }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(type.channelName, fontWeight = FontWeight.Medium)
                            Text(type.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = enabled, onCheckedChange = {
                            enabled = it
                            IncomeNotificationCenter.setEnabled(context, type, it)
                        })
                    }
                    if (type != IncomeNotificationType.values().last()) HorizontalDivider()
                }
            } }
        }
        item {
            Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اتوماسیون پس‌زمینه", fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("پایش خودکار کیف پول و طلا")
                        Text("بررسی فقط‌خواندنی، با اتصال اینترنت؛ حدوداً هر ۱۵ دقیقه", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = autoMonitor, onCheckedChange = onAutoMonitor)
                }
                val appContext = androidx.compose.ui.platform.LocalContext.current
                val monitorPrefs = remember { appContext.getSharedPreferences("khoshbakhti_settings", android.content.Context.MODE_PRIVATE) }
                Text(monitorPrefs.getString("auto_monitor_status", "هنوز پایش خودکاری ثبت نشده است.") ?: "هنوز پایش خودکاری ثبت نشده است.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("اجرای پس‌زمینه ممکن است به‌دلیل مدیریت باتری اندروید با تأخیر انجام شود. این گزینه فقط اطلاعات عمومی را می‌خواند و هیچ برداشت، سواپ یا انتقالی انجام نمی‌دهد.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
        item {
            Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("کیف پول مقصد", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = address, onValueChange = onAddress,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("آدرس عمومی Atomic Wallet") },
                    placeholder = { Text("آدرس عمومی شبکه موردنظر") },
                    singleLine = true
                )
                Text("فقط آدرس عمومی را وارد کنید؛ عبارت بازیابی و کلید خصوصی هرگز لازم نیست.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = rpcUrl, onValueChange = onRpcUrl, modifier = Modifier.fillMaxWidth(), label = { Text("EVM HTTPS RPC") }, singleLine = true)
                OutlinedTextField(value = nativeSymbol, onValueChange = { nativeSymbol = it.uppercase().filter(Char::isLetter).take(8); settingsPrefs.edit().putString("native_symbol", nativeSymbol).apply() }, modifier = Modifier.fillMaxWidth(), label = { Text("نماد کوین بومی شبکه (ETH / BNB / MATIC)") }, singleLine = true)
                Button(enabled = !checking, onClick = {
                    checking = true
                    walletStatus = "در حال خواندن موجودی عمومی از بلاک‌چین..."
                    scope.launch {
                        try {
                            nativeBalance = EvmWalletReader().readNativeBalance(rpcUrl.trim(), address.trim(), nativeSymbol.ifBlank { "ETH" })
                            val b = nativeBalance!!
                            walletStatus = "موجودی شبکه با موفقیت از RPC خوانده شد. بلاک: ${b.latestBlock}"
                        } catch (e: Exception) {
                            walletStatus = "بررسی ناموفق: ${e.message ?: "خطای نامشخص"}"
                        } finally { checking = false }
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    if (checking) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Icon(Icons.Default.AccountBalanceWallet, null)
                    Spacer(Modifier.width(8.dp)); Text(if (checking) "در حال بررسی..." else "بررسی موجودی واقعی کیف پول")
                }
                nativeBalance?.let { Text("${it.balance.stripTrailingZeros().toPlainString()} ${it.symbol}", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                Text(walletStatus, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider()
                Text("بررسی توکن ERC-20", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = tokenContract, onValueChange = { tokenContract = it.trim(); settingsPrefs.edit().putString("watch_token_contract", it.trim()).apply() }, modifier = Modifier.fillMaxWidth(), label = { Text("آدرس قرارداد توکن (برای پایش دوره‌ای)") }, singleLine = true)
                Button(enabled = !tokenChecking, onClick = {
                    tokenChecking = true
                    tokenBalance = null
                    scope.launch {
                        try { tokenBalance = EvmWalletReader().readErc20Balance(rpcUrl.trim(), address.trim(), tokenContract.trim()) }
                        catch (e: Exception) { walletStatus = "بررسی توکن ناموفق: ${e.message ?: "خطای نامشخص"}" }
                        finally { tokenChecking = false }
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    if (tokenChecking) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Icon(Icons.Default.AccountBalanceWallet, null)
                    Spacer(Modifier.width(8.dp)); Text(if (tokenChecking) "در حال بررسی توکن..." else "بررسی موجودی این توکن")
                }
                tokenBalance?.let { Text("${it.balance.stripTrailingZeros().toPlainString()} ${it.symbol}", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                Text("برای توکن‌های دیگر، آدرس قرارداد را از اکسپلورر رسمی شبکه بررسی کنید. موجودی صفر یا خطای RPC به‌تنهایی به معنی نبود دارایی در شبکه‌های دیگر نیست.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
        item {
            Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("وضعیت قابلیت‌های اجرایی", fontWeight = FontWeight.Bold)
                Text("خواندن موجودی کوین بومی و یک قرارداد ERC-20: فعال", color = MaterialTheme.colorScheme.primary)
                Text("پایش دوره‌ای کیف پول، قرارداد توکن انتخابی و قیمت طلا: با فعال‌سازی اتوماسیون اجرا می‌شود. مطالبه پاداش، سواپ و انتقال خودکار در این نسخه غیرفعال‌اند و کلیدهای نمایشی برداشت/تبدیل ارائه نمی‌شوند.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("هیچ عبارت بازیابی، کلید خصوصی یا رمز کیف پولی در خوشبختی درخواست یا ذخیره نمی‌شود. این نسخه فقط‌خواندنی است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
    }
}
@Composable
private fun ComingSoonScreen(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "بنگاه هوشمند خوشبختی",
            style = MaterialTheme.typography.titleLarge
        )
        Text(text = "این بخش به‌زودی فعال می‌شود")
    }
}
@Composable
private fun SettingSwitch(title: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Card { Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Switch(checked = checked, onCheckedChange = onChecked)
    } }
}
