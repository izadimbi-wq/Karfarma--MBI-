package com.izadimbi.karfarma

import android.os.Bundle
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.content.Context
import android.widget.Toast
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.izadimbi.karfarma.data.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private data class KarfarmaPalette(
    val navy: Color,
    val purple: Color,
    val background: Color,
    val softPurple: Color,
    val green: Color,
    val red: Color,
    val grayText: Color,
    val white: Color
)

private val LocalKarfarmaPalette = staticCompositionLocalOf {
    KarfarmaPalette(
        navy = Color(0xFF202B50),
        purple = Color(0xFF6555A5),
        background = Color(0xFFF6F5FA),
        softPurple = Color(0xFFEDE9F8),
        green = Color(0xFF25856C),
        red = Color(0xFFC44747),
        grayText = Color(0xFF77798A),
        white = Color.White
    )
}

private val Navy: Color
    @Composable get() = LocalKarfarmaPalette.current.navy
private val Purple: Color
    @Composable get() = LocalKarfarmaPalette.current.purple
private val Background: Color
    @Composable get() = LocalKarfarmaPalette.current.background
private val SoftPurple: Color
    @Composable get() = LocalKarfarmaPalette.current.softPurple
private val Green: Color
    @Composable get() = LocalKarfarmaPalette.current.green
private val Red: Color
    @Composable get() = LocalKarfarmaPalette.current.red
private val GrayText: Color
    @Composable get() = LocalKarfarmaPalette.current.grayText
private val White: Color
    @Composable get() = LocalKarfarmaPalette.current.white

private fun writePersianPdf(context: Context, uri: Uri, title: String, lines: List<String>) {
    val document = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val margin = 34f
    val contentWidth = pageWidth - margin * 2
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(45, 52, 65)
        textSize = 9.5f
    }
    val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(32, 43, 80)
        textSize = 11f
        isFakeBoldText = true
    }
    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 17f
        isFakeBoldText = true
    }
    val smallPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(95, 105, 120)
        textSize = 8f
    }
    var pageNumber = 0
    lateinit var page: PdfDocument.Page
    var y = 0f

    fun startNewPage() {
        if (pageNumber > 0) {
            val footer = "© @Izadimbi    |    صفحه $pageNumber"
            page.canvas.drawText(footer, margin, pageHeight - 18f, smallPaint)
            document.finishPage(page)
        }
        pageNumber++
        page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        val canvas = page.canvas
        canvas.drawColor(android.graphics.Color.WHITE)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(32, 43, 80) }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 76f, headerPaint)
        y = 27f
        val headerLayout = StaticLayout.Builder.obtain(title, 0, title.length, titlePaint, contentWidth.toInt())
            .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
            .setTextDirection(TextDirectionHeuristics.RTL).build()
        canvas.save()
        canvas.translate(margin, y)
        headerLayout.draw(canvas)
        canvas.restore()
        y = 92f
    }

    fun drawText(value: String, paint: TextPaint, spacing: Float = 4f, background: Int? = null) {
        val layout = StaticLayout.Builder.obtain(value, 0, value.length, paint, contentWidth.toInt())
            .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .build()
        val blockHeight = layout.height + 8f
        if (y + blockHeight > pageHeight - 42f) startNewPage()
        if (background != null) {
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = background }
            page.canvas.drawRoundRect(margin - 5f, y - 3f, pageWidth - margin + 5f, y + blockHeight - 2f, 5f, 5f, bg)
        }
        page.canvas.save()
        page.canvas.translate(margin, y)
        layout.draw(page.canvas)
        page.canvas.restore()
        y += blockHeight + spacing
    }

    startNewPage()
    lines.forEach { raw ->
        when {
            raw.startsWith("##") -> {
                y += 5f
                drawText(raw.removePrefix("##").trim(), headingPaint, 5f, android.graphics.Color.rgb(235, 239, 247))
                page.canvas.drawLine(margin, y - 2f, pageWidth - margin, y - 2f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(205, 213, 226); strokeWidth = 0.8f })
            }
            raw.startsWith("ROW|") -> drawText(raw.removePrefix("ROW|"), bodyPaint, 2f, android.graphics.Color.rgb(248, 249, 252))
            raw.startsWith("TOTAL|") -> drawText(raw.removePrefix("TOTAL|"), headingPaint, 5f, android.graphics.Color.rgb(232, 241, 237))
            raw.isBlank() -> y += 3f
            else -> drawText(raw, bodyPaint, 3f)
        }
    }
    page.canvas.drawText("© @Izadimbi    |    صفحه $pageNumber", margin, pageHeight - 18f, smallPaint)
    document.finishPage(page)
    try {
        context.contentResolver.openOutputStream(uri)?.use { document.writeTo(it) }
            ?: throw IllegalStateException("امکان ذخیره فایل PDF وجود ندارد.")
    } finally {
        document.close()
    }
}

private fun money(value: Long): String =
    NumberFormat.getNumberInstance(Locale("fa", "IR")).format(value)

private fun pdfMoney(value: Long): String = "\u200E${money(value)}\u200E"

private fun attendanceType(minutes: Int): String = when (minutes) {
    480 -> "روز کامل"
    240 -> "نیم‌روز"
    else -> "ساعتی"
}

private fun dayEquivalent(minutes: Int): String =
    NumberFormat.getNumberInstance(Locale("fa", "IR")).format(minutes / 480.0)

private fun String.toEnglishDigits(): String {
    val fa = "۰۱۲۳۴۵۶۷۸۹"
    val ar = "٠١٢٣٤٥٦٧٨٩"
    return map { ch ->
        when {
            ch in fa -> ('0'.code + fa.indexOf(ch)).toChar()
            ch in ar -> ('0'.code + ar.indexOf(ch)).toChar()
            else -> ch
        }
    }.joinToString("")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    dao: AppDao,
    themeMode: String,
    accentColor: String,
    onThemeModeChange: (String) -> Unit,
    onAccentColorChange: (String) -> Unit,
    workshopName: String,
    workshopLogoUri: String,
    onWorkshopNameChange: (String) -> Unit,
    onWorkshopLogoChange: (String) -> Unit,
    onBackup: () -> Unit,
    onInsert: (Worker) -> Unit
) {
    val workers by dao.observeWorkers()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var showAdd by remember { mutableStateOf(false) }
    var showWorkPicker by remember { mutableStateOf(false) }
    var workEntryWorker by remember { mutableStateOf<Worker?>(null) }
    val homeScope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<Worker?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showWorkshopSettings by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val workshopLogoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) { }
            onWorkshopLogoChange(uri.toString())
        }
    }

    var showEquipment by remember { mutableStateOf(false) }
    var showFinance by remember { mutableStateOf(false) }
    var showReports by remember { mutableStateOf(false) }
    var workerQuery by remember { mutableStateOf("") }
    val filteredWorkers = workers.filter {
        "${it.firstName} ${it.lastName}".contains(workerQuery.trim(), ignoreCase = true) ||
            it.phone.contains(workerQuery.trim())
    }
    val activeCount = workers.count { it.active }
    val allEntries by dao.observeAllWorkEntries().collectAsStateWithLifecycle(initialValue = emptyList())
    val allPayments by dao.observeAllPayments().collectAsStateWithLifecycle(initialValue = emptyList())
    val allAdvances by dao.observeAllAdvances().collectAsStateWithLifecycle(initialValue = emptyList())
    val equipmentItems by dao.observeEquipmentItems().collectAsStateWithLifecycle(initialValue = emptyList())
    val totalEarned = allEntries.sumOf { it.regularAmount + it.overtimeAmount }
    val totalPaid = allPayments.sumOf { it.amount }
    val totalAdvances = allAdvances.sumOf { it.amount }
    val accountBalance = totalEarned - totalPaid - totalAdvances
    val lowStockCount = equipmentItems.count { it.minimumQuantity > 0 && it.quantity <= it.minimumQuantity }
    val recentPayments = allPayments.sortedByDescending { it.createdAt }.take(3)
    val workerNames = workers.associate { it.id to "${it.firstName} ${it.lastName}" }

    Scaffold(
        containerColor = Background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Text(
                                "☰",
                                color = Navy,
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("صفحه اصلی") },
                                onClick = { menuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("افزودن کارگر") },
                                onClick = { menuExpanded = false; showAdd = true }
                            )
                            DropdownMenuItem(
                                text = { Text("انبار تجهیزات") },
                                onClick = {
                                    menuExpanded = false
                                    showEquipment = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("پشتیبان‌گیری اطلاعات") },
                                onClick = {
                                    menuExpanded = false
                                    onBackup()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("امور مالی و پرداخت‌ها") },
                                onClick = {
                                    menuExpanded = false
                                    showFinance = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("گزارش‌ها") },
                                onClick = {
                                    menuExpanded = false
                                    showReports = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("اطلاعات کارگاه") },
                                onClick = {
                                    menuExpanded = false
                                    showWorkshopSettings = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("تنظیمات") },
                                onClick = {
                                    menuExpanded = false
                                    showSettings = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("درباره برنامه") },
                                onClick = {
                                    menuExpanded = false
                                    showAbout = true
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("خروج از برنامه", color = Red) },
                                onClick = {
                                    menuExpanded = false
                                    showExitConfirm = true
                                }
                            )
                        }
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (workshopLogoUri.isNotBlank()) {
                            AsyncImage(
                                model = Uri.parse(workshopLogoUri),
                                contentDescription = "لوگوی کارگاه",
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.karfarma_logo),
                                contentDescription = "لوگوی کارفرما",
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }

                        Spacer(Modifier.width(10.dp))

                        Column {
                            Text(
                                workshopName.ifBlank { "نام کارگاه را وارد کنید" },
                                color = Navy,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                "مدیریت کارگاه | کارفرما MBI",
                                color = GrayText,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Background
                )
            )
        },
        bottomBar = {
            Text(
                "© @Izadimbi",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                color = GrayText,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                style = MaterialTheme.typography.labelSmall
            )
        },
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Navy
                    )
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "خوش آمدید",
                            color = White.copy(alpha = .75f)
                        )
                        Text(
                            workshopName.ifBlank { "مدیریت هوشمند کارگران" },
                            color = White,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "ثبت کارکرد روزانه، اضافه‌کاری شناور و محاسبه خودکار دستمزد",
                            color = White.copy(alpha = .85f)
                        )
                        Text(
                            "اطلاعات به صورت محلی روی دستگاه ذخیره می‌شود.",
                            color = White.copy(alpha = .65f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryCard(
                        Modifier.weight(1f),
                        "کل کارگران",
                        money(workers.size.toLong()),
                        Purple
                    )

                    SummaryCard(
                        Modifier.weight(1f),
                        "کارگران فعال",
                        money(activeCount.toLong()),
                        Green
                    )
                }
            }

            item {
                Text(
                    "خلاصه مالی کارگاه",
                    color = Navy,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        SummaryCard(Modifier.weight(1f), "دستمزد ثبت‌شده", money(totalEarned), Purple)
                        SummaryCard(Modifier.weight(1f), "پرداخت‌شده", money(totalPaid), Green)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        SummaryCard(Modifier.weight(1f), "مساعده", money(totalAdvances), Red)
                        SummaryCard(Modifier.weight(1f), "مانده حساب", money(accountBalance), if (accountBalance >= 0) Green else Red)
                    }
                    Text("مبالغ به تومان هستند.", color = GrayText, style = MaterialTheme.typography.labelSmall)
                }
            }

            item {
                Text("ثبت اطلاعات", color = Navy, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeActionCard(
                        modifier = Modifier.weight(1f),
                        title = "ثبت کارکرد روزانه",
                        subtitle = "روزانه، نیم‌روز یا ساعتی",
                        symbol = "◷",
                        accent = Purple,
                        onClick = { showWorkPicker = true }
                    )
                    HomeActionCard(
                        modifier = Modifier.weight(1f),
                        title = "ثبت سوابق مالی",
                        subtitle = "پرداخت و مساعده",
                        symbol = "＋",
                        accent = Green,
                        onClick = { showFinance = true }
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = White)
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("وضعیت انبار تجهیزات", color = Navy, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            TextButton(onClick = { showEquipment = true }) { Text("مشاهده انبار") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("اقلام ثبت‌شده: ${equipmentItems.size}", color = GrayText)
                            Text("نیازمند تأمین: $lowStockCount", color = if (lowStockCount > 0) Red else Green)
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = White)
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("آخرین پرداخت‌ها", color = Navy, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            TextButton(onClick = { showFinance = true }) { Text("امور مالی") }
                        }
                        if (recentPayments.isEmpty()) {
                            Text("هنوز پرداختی ثبت نشده است.", color = GrayText, style = MaterialTheme.typography.bodySmall)
                        } else {
                            recentPayments.forEach { payment ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(workerNames[payment.workerId] ?: "کارگر حذف‌شده", color = Navy, fontWeight = FontWeight.Medium)
                                        Text("${payment.dateJalali} | ${payment.method}", color = GrayText, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text("${money(payment.amount)} تومان", color = Green, fontWeight = FontWeight.Bold)
                                }
                                HorizontalDivider(color = Background)
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = workerQuery,
                    onValueChange = { workerQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("جست‌وجوی نام یا شماره تماس کارگر") },
                    leadingIcon = { Text("⌕", color = GrayText) },
                    shape = RoundedCornerShape(14.dp)
                )
            }

            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "فهرست کارگران",
                        color = Navy,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        "برای ثبت کارکرد یا مشاهده سوابق، کارگر را انتخاب کنید.",
                        color = GrayText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (workers.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = White
                        ),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "هنوز کارگری ثبت نشده است",
                                color = Navy,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { showAdd = true }) {
                                Text("ثبت اولین کارگر")
                            }
                        }
                    }
                }
            } else {
                items(filteredWorkers, key = { it.id }) { worker ->
                    Card(
                        onClick = { selected = worker },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = White
                        ),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (worker.photoUri.isNotBlank()) {
                                AsyncImage(
                                    model = worker.photoUri,
                                    contentDescription = "عکس ${worker.firstName}",
                                    modifier = Modifier.size(52.dp).clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(SoftPurple),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        worker.firstName.take(1),
                                        color = Purple,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(
                                Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "${worker.firstName} ${worker.lastName}",
                                    color = Navy,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "دستمزد روزانه: ${money(worker.dailyWage)} تومان",
                                    color = GrayText,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(if (worker.insured) "بیمه دارد" else "بدون بیمه",
                                        color = if (worker.insured) Green else Red,
                                        style = MaterialTheme.typography.labelSmall)
                                    Text("•", color = GrayText, style = MaterialTheme.typography.labelSmall)
                                    Text(if (worker.active) "فعال" else "غیرفعال",
                                        color = if (worker.active) Green else GrayText,
                                        style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            Text(
                                "مشاهده",
                                color = Purple,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
        if (showWorkshopSettings) {
        WorkshopSettingsDialog(
            workshopName = workshopName,
            workshopLogoUri = workshopLogoUri,
            onNameChange = onWorkshopNameChange,
            onChooseLogo = { workshopLogoPicker.launch(arrayOf("image/*")) },
            onRemoveLogo = { onWorkshopLogoChange("") },
            onDismiss = { showWorkshopSettings = false }
        )
    }

    if (showSettings) {
        SettingsDialog(
            themeMode,
            accentColor,
            onThemeModeChange,
            onAccentColorChange
        ) {
            showSettings = false
        }
    }

    if (showEquipment) {
        EquipmentInventoryDialog(
            dao = dao,
            onDismiss = { showEquipment = false }
        )
    }

    if (showFinance) {
        FinanceOverviewDialog(
            workers = workers,
            dao = dao,
            onDismiss = { showFinance = false }
        )
    }

    if (showReports) {
        ReportsDialog(
            workers = workers,
            dao = dao,
            onDismiss = { showReports = false }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("خروج از برنامه") },
            text = { Text("آیا مطمئن هستید که می‌خواهید از برنامه خارج شوید؟") },
            confirmButton = {
                TextButton(onClick = {
                    showExitConfirm = false
                    (context as? Activity)?.finish()
                }) { Text("خروج", color = Red) }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("انصراف") }
            }
        )
    }

    if (showAbout) {
        AboutDialog {
            showAbout = false
        }
    }

    if (showAdd) {
        AddWorkerDialog(
            onDismiss = { showAdd = false },
            onSave = {
                onInsert(it)
                showAdd = false
            }
        )
    }

    if (showWorkPicker) {
        AlertDialog(
            onDismissRequest = { showWorkPicker = false },
            title = { Text("انتخاب کارگر برای ثبت کارکرد") },
            text = {
                if (workers.isEmpty()) Text("ابتدا از منوی سه‌خطی یک کارگر اضافه کنید.")
                else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    workers.filter { it.active }.forEach { workerItem ->
                        TextButton(
                            onClick = {
                                workEntryWorker = workerItem
                                showWorkPicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("${workerItem.firstName} ${workerItem.lastName}") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showWorkPicker = false }) { Text("بستن") } }
        )
    }

    workEntryWorker?.let { workerItem ->
        AddWorkEntryDialog(
            worker = workerItem,
            onDismiss = { workEntryWorker = null },
            onSave = { entry ->
                homeScope.launch { dao.insertWorkEntry(entry) }
                workEntryWorker = null
            }
        )
    }

    selected?.let { worker ->
        WorkerDetailsDialog(worker, dao) {
            selected = null
        }
    }
}

@Composable
private fun HomeActionCard(
    modifier: Modifier,
    title: String,
    subtitle: String,
    symbol: String,
    accent: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = .12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(symbol, color = accent, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge)
            }
            Text(title, color = Navy, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall)
            Text(subtitle, color = GrayText, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun SummaryCard(
    modifier: Modifier,
    title: String,
    value: String,
    accent: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                Modifier.width(4.dp).height(34.dp)
                    .clip(RoundedCornerShape(4.dp)).background(accent)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(title, color = GrayText, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                Text(value, color = Navy, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
        }
    }
}

@Composable
private fun KarfarmaTheme(
    themeMode: String,
    accentColor: String,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }

    val accent = when (accentColor) {
        "BLUE" -> Color(0xFF2878C8)
        "GREEN" -> Color(0xFF25856C)
        "TEAL" -> Color(0xFF008C95)
        "BURGUNDY" -> Color(0xFF9B3155)
        else -> Color(0xFF6555A5)
    }

    val palette = remember(dark, accentColor) {
        KarfarmaPalette(
            navy = if (dark) Color(0xFFE7E8F0) else Color(0xFF202B50),
            purple = accent,
            background = if (dark) Color(0xFF10121A) else Color(0xFFF6F5FA),
            softPurple = if (dark) Color(0xFF29253A) else accent.copy(alpha = 0.12f),
            green = if (dark) Color(0xFF55B99A) else Color(0xFF25856C),
            red = if (dark) Color(0xFFFF7777) else Color(0xFFC44747),
            grayText = if (dark) Color(0xFFB2B4C2) else Color(0xFF77798A),
            white = if (dark) Color(0xFF1B1E2A) else Color.White
        )
    }

    val scheme = if (dark) {
        darkColorScheme(
            primary = accent,
            secondary = palette.green,
            background = palette.background,
            surface = palette.white,
            onSurface = palette.navy
        )
    } else {
        lightColorScheme(
            primary = accent,
            secondary = palette.green,
            background = palette.background,
            surface = palette.white,
            onSurface = palette.navy
        )
    }

    CompositionLocalProvider(LocalKarfarmaPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}


private fun createLocalBackup(context: Context): File {
    val database = context.getDatabasePath("karfarma_mbi.db")
    val backupDir = File(context.filesDir, "karfarma_backups").apply { mkdirs() }
    val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(java.util.Date())
    val target = File(backupDir, "Karfarma_MBI_$stamp.zip")
    val roomDb = AppDatabase.get(context).openHelper.writableDatabase
    roomDb.query("PRAGMA wal_checkpoint(FULL)").use { }
    ZipOutputStream(FileOutputStream(target)).use { zip ->
        fun addFile(file: File, entryName: String) {
            if (!file.exists() || !file.isFile) return
            zip.putNextEntry(ZipEntry(entryName))
            file.inputStream().use { input -> input.copyTo(zip) }
            zip.closeEntry()
        }
        var attachmentIndex = 0
        fun addUri(uriText: String, folder: String) {
            if (uriText.isBlank()) return
            val uri = Uri.parse(uriText)
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("یکی از فایل‌های پیوست قابل خواندن نیست: $uriText")
            attachmentIndex++
            zip.putNextEntry(ZipEntry("$folder/attachment_$attachmentIndex"))
            input.use { it.copyTo(zip) }
            zip.closeEntry()
        }
        addFile(database, "database/karfarma_mbi.db")
        addFile(File(database.path + "-wal"), "database/karfarma_mbi.db-wal")
        addFile(File(database.path + "-shm"), "database/karfarma_mbi.db-shm")
        addFile(File(context.applicationInfo.dataDir, "shared_prefs/karfarma_settings.xml"), "settings/karfarma_settings.xml")
        val attachmentQueries = listOf(
            "SELECT photoUri FROM workers WHERE photoUri != ''",
            "SELECT uri FROM worker_documents WHERE uri != ''",
            "SELECT receiptUri FROM payments WHERE receiptUri != ''"
        )
        attachmentQueries.forEachIndexed { index, sql ->
            roomDb.query(sql).use { cursor ->
                while (cursor.moveToNext()) addUri(cursor.getString(0), "attachments/type_$index")
            }
        }
        val logoUri = context.getSharedPreferences("karfarma_settings", Context.MODE_PRIVATE)
            .getString("workshop_logo_uri", "") ?: ""
        if (logoUri.isNotBlank()) addUri(logoUri, "attachments/workshop_logo")
    }
    if (target.length() <= 0L) {
        target.delete()
        throw IllegalStateException("فایل پشتیبان خالی ایجاد شد.")
    }
    return target
}

@Composable
private fun MandatoryBackupScreen(
    busy: Boolean,
    error: String,
    onCreateBackup: () -> Unit
) {
    Surface(Modifier.fillMaxSize(), color = Background) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("تهیه نسخه پشتیبان الزامی است", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Navy)
            Spacer(Modifier.height(12.dp))
            Text("برای ورود به برنامه، ابتدا باید اولین نسخه پشتیبان با موفقیت ذخیره شود. این نسخه روی حافظه داخلی گوشی نگهداری خواهد شد.", color = GrayText)
            if (error.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(error, color = Red)
            }
            Spacer(Modifier.height(20.dp))
            Button(onClick = onCreateBackup, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (busy) "در حال تهیه نسخه پشتیبان..." else "تهیه اولین نسخه پشتیبان")
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    private val dao by lazy { AppDatabase.get(this).dao() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val prefs = remember {
                getSharedPreferences("karfarma_settings", MODE_PRIVATE)
            }

            var themeMode by remember {
                mutableStateOf(prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM")
            }

            var accentColor by remember {
                mutableStateOf(prefs.getString("accent_color", "PURPLE") ?: "PURPLE")
            }
            var workshopName by remember {
                mutableStateOf(prefs.getString("workshop_name", "") ?: "")
            }
            var workshopLogoUri by remember {
                mutableStateOf(prefs.getString("workshop_logo_uri", "") ?: "")
            }
            var backupReady by remember { mutableStateOf(prefs.getBoolean("first_backup_completed", false)) }
            var backupBusy by remember { mutableStateOf(false) }
            var backupError by remember { mutableStateOf("") }

            KarfarmaTheme(
                themeMode = themeMode,
                accentColor = accentColor
            ) {
                Surface(
                    Modifier.fillMaxSize(),
                    color = Background
                ) {
                    if (!backupReady) {
                        MandatoryBackupScreen(
                            busy = backupBusy,
                            error = backupError,
                            onCreateBackup = {
                                if (!backupBusy) {
                                    backupBusy = true
                                    backupError = ""
                                    lifecycleScope.launch {
                                        try {
                                            val file = createLocalBackup(this@MainActivity)
                                            prefs.edit()
                                                .putBoolean("first_backup_completed", true)
                                                .putString("last_backup_file", file.absolutePath)
                                                .putLong("last_backup_time", System.currentTimeMillis())
                                                .apply()
                                            backupReady = true
                                        } catch (e: Exception) {
                                            backupError = "تهیه نسخه پشتیبان ناموفق بود: ${e.message ?: "خطای نامشخص"}"
                                        } finally {
                                            backupBusy = false
                                        }
                                    }
                                }
                            }
                        )
                    } else HomeScreen(
                        dao = dao,
                        themeMode = themeMode,
                        accentColor = accentColor,
                        onThemeModeChange = {
                            themeMode = it
                            prefs.edit().putString("theme_mode", it).apply()
                        },
                        onAccentColorChange = {
                            accentColor = it
                            prefs.edit().putString("accent_color", it).apply()
                        },
                        workshopName = workshopName,
                        workshopLogoUri = workshopLogoUri,
                        onWorkshopNameChange = {
                            workshopName = it
                            prefs.edit().putString("workshop_name", it).apply()
                        },
                        onWorkshopLogoChange = {
                            workshopLogoUri = it
                            prefs.edit().putString("workshop_logo_uri", it).apply()
                        },
                        onBackup = {
                            if (!backupBusy) {
                                backupBusy = true
                                lifecycleScope.launch {
                                    try {
                                        val file = createLocalBackup(this@MainActivity)
                                        prefs.edit()
                                            .putString("last_backup_file", file.absolutePath)
                                            .putLong("last_backup_time", System.currentTimeMillis())
                                            .apply()
                                        Toast.makeText(
                                            this@MainActivity,
                                            "نسخه پشتیبان ذخیره شد: ${file.name}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "تهیه پشتیبان ناموفق بود: ${e.message ?: "خطای نامشخص"}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } finally {
                                        backupBusy = false
                                    }
                                }
                            }
                        },
                        onInsert = { worker ->
                            lifecycleScope.launch {
                                dao.insertWorker(worker)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AddWorkerDialog(
    onDismiss: () -> Unit,
    onSave: (Worker) -> Unit,
    existingWorker: Worker? = null
) {
    BackHandler(enabled = true) { /* Keep form open; system IME handles keyboard dismissal first. */ }

    var first by remember(existingWorker?.id) { mutableStateOf(existingWorker?.firstName ?: "") }
    var last by remember(existingWorker?.id) { mutableStateOf(existingWorker?.lastName ?: "") }
    var phone by remember(existingWorker?.id) { mutableStateOf(existingWorker?.phone ?: "") }
    var account by remember(existingWorker?.id) { mutableStateOf(existingWorker?.accountNumber ?: "") }
    var card by remember(existingWorker?.id) { mutableStateOf(existingWorker?.cardNumber ?: "") }
    var skills by remember(existingWorker?.id) { mutableStateOf(existingWorker?.skills ?: "") }
    var wage by remember(existingWorker?.id) { mutableStateOf(existingWorker?.dailyWage?.toString() ?: "") }
    var overtime by remember(existingWorker?.id) { mutableStateOf(existingWorker?.defaultOvertimeHourlyRate?.toString() ?: "") }
    var insured by remember(existingWorker?.id) { mutableStateOf(existingWorker?.insured ?: false) }
    var maritalStatus by remember(existingWorker?.id) { mutableStateOf(existingWorker?.maritalStatus ?: "مجرد") }
    var childrenCount by remember(existingWorker?.id) { mutableStateOf(existingWorker?.childrenCount?.toString() ?: "0") }
    var address by remember(existingWorker?.id) { mutableStateOf(existingWorker?.address ?: "") }
    var contractDuration by remember(existingWorker?.id) { mutableStateOf(existingWorker?.contractDuration ?: "") }
    var contractNumber by remember(existingWorker?.id) { mutableStateOf(existingWorker?.contractNumber ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        title = { Text(if (existingWorker == null) "ثبت کارگر جدید" else "ویرایش اطلاعات کارگر") },
        text = {
            LazyColumn(
                Modifier.heightIn(max = 470.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                item {
                    OutlinedTextField(
                        first, { first = it },
                        label = { Text("نام") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        last, { last = it },
                        label = { Text("نام خانوادگی") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        phone, { phone = it },
                        label = { Text("شماره تماس") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text("وضعیت تأهل", fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        listOf("مجرد", "متأهل").forEach { option ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = maritalStatus == option,
                                    onClick = { maritalStatus = option }
                                )
                                Text(option)
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = childrenCount,
                        onValueChange = { childrenCount = it },
                        label = { Text("تعداد فرزندان") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                item {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("آدرس محل سکونت") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
                item {
                    OutlinedTextField(
                        value = contractDuration,
                        onValueChange = { contractDuration = it },
                        label = { Text("مدت قرارداد (مثلاً ۳ ماهه یا از تاریخ تا تاریخ)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = contractNumber,
                        onValueChange = { contractNumber = it },
                        label = { Text("شماره قرارداد") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        account, { account = it },
                        label = { Text("شماره حساب") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        card, { card = it },
                        label = { Text("شماره کارت") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        skills, { skills = it },
                        label = { Text("مهارت / سمت") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = insured,
                            onCheckedChange = { insured = it }
                        )
                        Text("بیمه‌شده")
                    }
                }
                item {
                    OutlinedTextField(
                        wage, { wage = it },
                        label = { Text("دستمزد روزانه (تومان)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        )
                    )
                }
                item {
                    OutlinedTextField(
                        overtime, { overtime = it },
                        label = { Text("نرخ اضافه‌کاری ساعتی") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = first.isNotBlank() && last.isNotBlank(),
                onClick = {
                    onSave(
                        Worker(
                            id = existingWorker?.id ?: 0L,
                            firstName = first.trim(),
                            lastName = last.trim(),
                            phone = phone,
                            accountNumber = account,
                            cardNumber = card,
                            skills = skills,
                            dailyWage = wage.toEnglishDigits().toLongOrNull() ?: 0L,
                            defaultOvertimeHourlyRate =
                                overtime.toEnglishDigits().toLongOrNull() ?: 0L,
                            insured = insured,
                            maritalStatus = maritalStatus,
                            childrenCount = childrenCount.toEnglishDigits().toIntOrNull() ?: 0,
                            address = address.trim(),
                            contractDuration = contractDuration.trim(),
                            contractNumber = contractNumber.trim(),
                            active = existingWorker?.active ?: true,
                            createdAt = existingWorker?.createdAt ?: System.currentTimeMillis(),
                            photoUri = existingWorker?.photoUri ?: ""
                        )
                    )
                }
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
private fun WorkerDetailsDialog(
    worker: Worker,
    dao: AppDao,
    onDismiss: () -> Unit
) {
    val earned by dao.observeEarned(worker.id)
        .collectAsStateWithLifecycle(initialValue = 0L)
    val paid by dao.observePaid(worker.id)
        .collectAsStateWithLifecycle(initialValue = 0L)
    val advanceTotal by dao.observeAdvanceTotal(worker.id)
        .collectAsStateWithLifecycle(initialValue = 0L)
    val advances by dao.observeAdvances(worker.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val entries by dao.observeWorkEntries(worker.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val paymentsForReport by dao.observePayments(worker.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val context = LocalContext.current
    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val reportLines = buildList {
                add("نام: ${worker.firstName} ${worker.lastName}")
                add("شماره تماس: ${worker.phone}")
                add("وضعیت تأهل: ${worker.maritalStatus} | فرزندان: ${worker.childrenCount}")
                add("نشانی: ${worker.address}")
                add("مدت قرارداد: ${worker.contractDuration} | شماره قرارداد: ${worker.contractNumber}")
                add("وضعیت بیمه: ${if (worker.insured) "بیمه‌شده" else "فاقد بیمه"}")
                add(" ")
                add("## سوابق کارکرد")
                entries.forEach { e ->
                    add("${e.dateJalali} | ${attendanceType(e.regularMinutes)} | معادل روز: ${dayEquivalent(e.regularMinutes)} | کار عادی: ${e.regularMinutes} دقیقه | اضافه‌کاری: ${e.overtimeMinutes} دقیقه")
                    add("دستمزد: ${money(e.regularAmount + e.overtimeAmount)} تومان")
                    if (e.note.isNotBlank()) add("شرح فعالیت روزانه: ${e.note}")
                }
                add(" ")
                add("## سوابق پرداخت")
                paymentsForReport.forEach { p ->
                    add("${p.dateJalali} | ${money(p.amount)} تومان | ${p.method} | کد پیگیری: ${p.trackingCode}")
                }
                add(" ")
                add("## سوابق مساعده")
                advances.forEach { a ->
                    add("${a.dateJalali} | ${money(a.amount)} تومان | مهلت تسویه: ${a.dueDateJalali}")
                    if (a.note.isNotBlank()) add("توضیحات: ${a.note}")
                }
                add(" ")
                add("## جمع‌بندی مالی")
                add("TOTAL|مجموع دستمزد: ${pdfMoney(earned)} تومان")
                add("TOTAL|مجموع پرداخت: ${pdfMoney(paid)} تومان")
                add("TOTAL|مجموع مساعده: ${pdfMoney(advanceTotal)} تومان")
                add("TOTAL|مانده حساب: ${pdfMoney(earned - paid - advanceTotal)} تومان")
                add("© @Izadimbi")
            }
            try {
                writePersianPdf(context, uri, "گزارش تفصیلی پرونده کارگر", reportLines)
                Toast.makeText(context, "گزارش PDF با موفقیت ذخیره شد.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "خطا در ساخت گزارش: " + (e.message ?: "خطای نامشخص"), Toast.LENGTH_LONG).show()
            }
        }
    }

    var showEditWorker by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<WorkEntry?>(null) }
    var editingPayment by remember { mutableStateOf<Payment?>(null) }
    var editingAdvance by remember { mutableStateOf<WorkerAdvance?>(null) }
    var showWorkEntry by remember { mutableStateOf(false) }
    var showPayments by remember { mutableStateOf(false) }
    var showAdvance by remember { mutableStateOf(false) }
    var showMedia by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("${worker.firstName} ${worker.lastName}")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("شماره تماس: ${worker.phone}")
                Text("وضعیت تأهل: ${worker.maritalStatus}")
                Text("تعداد فرزندان: ${worker.childrenCount}")
                Text("آدرس سکونت: ${worker.address.ifBlank { "ثبت نشده" }}")
                Text("مدت قرارداد: ${worker.contractDuration.ifBlank { "ثبت نشده" }}")
                Text("شماره قرارداد: ${worker.contractNumber.ifBlank { "ثبت نشده" }}")
                Text("شماره حساب: ${worker.accountNumber}")
                Text("شماره کارت: ${worker.cardNumber}")
                Text("مهارت / سمت: ${worker.skills}")
                Text(
                    "وضعیت بیمه: ${if (worker.insured) "بیمه‌شده" else "فاقد بیمه"}",
                    color = if (worker.insured) Green else Red
                )

                OutlinedButton(
                    onClick = { showEditWorker = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("ویرایش اطلاعات کارگر") }

                HorizontalDivider()

                Text("خلاصه مالی", color = Purple, fontWeight = FontWeight.Bold)
                Text("مجموع دستمزد ثبت‌شده: ${money(earned)} تومان")
                Text("مجموع پرداخت‌ها: ${money(paid)} تومان")
                Text("مجموع مساعده‌ها: ${money(advanceTotal)} تومان")
                val balanceAfterAdvances = earned - paid - advanceTotal
                Text(
                    "مانده حساب پس از مساعده: ${money(balanceAfterAdvances)} تومان",
                    color = if (balanceAfterAdvances >= 0) Green else Red
                )
                Text(
                    "نرخ اضافه‌کاری: ${money(worker.defaultOvertimeHourlyRate)} تومان"
                )

                HorizontalDivider()

                OutlinedButton(
                    onClick = { showMedia = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("عکس و مدارک پرونده کارگر")
                }
                OutlinedButton(
                    onClick = {
                        pdfLauncher.launch("گزارش-${worker.firstName}-${worker.lastName}.pdf")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("خروجی PDF پرونده و سوابق مالی")
                }

                Button(
                    onClick = { showWorkEntry = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ثبت کارکرد روزانه")
                }

                OutlinedButton(
                    onClick = { showPayments = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("مشاهده سوابق پرداخت")
                }
                OutlinedButton(
                    onClick = { showAdvance = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ثبت مساعده از حقوق آینده")
                }
                if (advances.isNotEmpty()) {
                    Text("سوابق مساعده", color = Purple, fontWeight = FontWeight.Bold)
                    advances.forEach { advance ->
                        Text("${advance.dateJalali} | ${money(advance.amount)} تومان" +
                            if (advance.dueDateJalali.isNotBlank()) " | تسویه تا ${advance.dueDateJalali}" else "")
                        if (advance.note.isNotBlank()) Text("توضیح: ${advance.note}")
                        TextButton(onClick = { editingAdvance = advance }) { Text("ویرایش مساعده") }
                    }
                }

                Text("سوابق کارکرد", color = Purple, fontWeight = FontWeight.Bold)

                if (entries.isEmpty()) {
                    Text("هنوز کارکردی ثبت نشده است.")
                } else {
                    LazyColumn(
                        Modifier.heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        items(entries, key = { it.id }) { entry ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = Background
                                )
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(entry.dateJalali, fontWeight = FontWeight.Bold)
                                    Text("نوع کارکرد: ${attendanceType(entry.regularMinutes)} | معادل روز: ${dayEquivalent(entry.regularMinutes)}")
                                    Text("کار عادی: ${entry.regularMinutes / 60} ساعت و ${entry.regularMinutes % 60} دقیقه")
                                    Text("اضافه‌کاری: ${entry.overtimeMinutes / 60} ساعت و ${entry.overtimeMinutes % 60} دقیقه")
                                    Text("دستمزد عادی: ${money(entry.regularAmount)} تومان")
                                    Text("مبلغ اضافه‌کاری: ${money(entry.overtimeAmount)} تومان")
                                    Text(
                                        "جمع روز: ${money(entry.regularAmount + entry.overtimeAmount)} تومان",
                                        color = Green
                                    )
                                    if (entry.note.isNotBlank()) {
                                        Text("شرح فعالیت روزانه: ${entry.note}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )

    if (showEditWorker) {
        AddWorkerDialog(
            existingWorker = worker,
            onDismiss = { showEditWorker = false },
            onSave = { updated ->
                scope.launch { dao.updateWorker(updated) }
                showEditWorker = false
            }
        )
    }

    if (showWorkEntry) {
        AddWorkEntryDialog(
            worker = worker,
            onDismiss = { showWorkEntry = false },
            onSave = {
                scope.launch { dao.insertWorkEntry(it) }
                showWorkEntry = false
            }
        )
    }

    editingEntry?.let { entry ->
        AddWorkEntryDialog(
            worker = worker,
            initialEntry = entry,
            onDismiss = { editingEntry = null },
            onSave = { updated ->
                scope.launch { dao.updateWorkEntry(updated) }
                editingEntry = null
            }
        )
    }

    editingPayment?.let { payment ->
        AddPaymentDialog(
            worker = worker,
            initialPayment = payment,
            onDismiss = { editingPayment = null },
            onSave = { updated ->
                scope.launch { dao.updatePayment(updated) }
                editingPayment = null
            }
        )
    }

    editingAdvance?.let { advance ->
        AddAdvanceDialog(
            worker = worker,
            initialAdvance = advance,
            onDismiss = { editingAdvance = null },
            onSave = { updated ->
                scope.launch { dao.updateAdvance(updated) }
                editingAdvance = null
            }
        )
    }

    if (showPayments) {
        PaymentHistoryDialog(
            workerId = worker.id,
            dao = dao,
            onEdit = { editingPayment = it },
            onDismiss = { showPayments = false }
        )
    }

    if (showMedia) {
        WorkerMediaDialog(
            worker = worker,
            dao = dao,
            onDismiss = { showMedia = false }
        )
    }

    if (showAdvance) {
        AddAdvanceDialog(
            worker = worker,
            onDismiss = { showAdvance = false },
            onSave = { advance ->
                scope.launch { dao.insertAdvance(advance) }
                showAdvance = false
            }
        )
    }
}

private fun div(a: Int, b: Int) = a / b

private fun mod(a: Int, b: Int): Int = ((a % b) + b) % b

private fun g2d(gy: Int, gm: Int, gd: Int): Int {
    var d = div((gy + div(gm - 8, 6) + 100100) * 1461, 4)
    d += div(153 * mod(gm + 9, 12) + 2, 5) + gd - 34840408
    d -= div(div(gy + 100100 + div(gm - 8, 6), 100) * 3, 4) - 752
    return d
}

private fun d2j(jdn: Int): Triple<Int, Int, Int> {
    var depoch = jdn - g2d(621, 3, 21)
    var jy = -1 + 33 * div(depoch, 12053)
    depoch = mod(depoch, 12053)
    jy += 4 * div(depoch, 1461)
    depoch = mod(depoch, 1461)

    if (depoch > 365) {
        jy += div(depoch - 1, 365)
        depoch = mod(depoch - 1, 365)
    }

    val jm: Int
    val jd: Int

    if (depoch < 186) {
        jm = 1 + div(depoch, 31)
        jd = 1 + mod(depoch, 31)
    } else {
        jm = 7 + div(depoch - 186, 30)
        jd = 1 + mod(depoch - 186, 30)
    }

    return Triple(jy, jm, jd)
}

private fun jalCal(jy: Int): Pair<Int, Int> {
    val breaks = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818,
        1111, 1181, 1210, 1635, 2060, 2097,
        2192, 2262, 2324, 2394, 2456, 3178
    )

    val gy = jy + 621
    var leapJ = -14
    var jp = breaks[0]
    var jump = 0

    for (i in 1 until breaks.size) {
        val jm = breaks[i]
        jump = jm - jp
        if (jy < jm) break
        leapJ += div(jump, 33) * 8 + div(mod(jump, 33), 4)
        jp = jm
    }

    var n = jy - jp
    leapJ += div(n, 33) * 8 + div(mod(n, 33) + 3, 4)

    if (mod(jump, 33) == 4 && jump - n == 4) leapJ++

    val leapG = div(gy, 4) -
        div((div(gy, 100) + 1) * 3, 4) - 150

    return Pair(gy, 20 + leapJ - leapG)
}

private fun j2d(jy: Int, jm: Int, jd: Int): Int {
    val (gy, march) = jalCal(jy)
    return g2d(gy, 3, march) +
        (jm - 1) * 31 - div(jm, 7) * (jm - 7) + jd - 1
}

private fun isJalaliLeap(year: Int): Boolean {
    val breaks = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818,
        1111, 1181, 1210, 1635, 2060, 2097,
        2192, 2262, 2324, 2394, 2456, 3178
    )

    var leapJ = -14
    var jp = breaks[0]
    var jump = 0

    for (i in 1 until breaks.size) {
        val jm = breaks[i]
        jump = jm - jp
        if (year < jm) break
        leapJ += div(jump, 33) * 8 + div(mod(jump, 33), 4)
        jp = jm
    }

    val n = year - jp
    leapJ += div(n, 33) * 8 + div(mod(n, 33) + 3, 4)

    if (mod(jump, 33) == 4 && jump - n == 4) leapJ++

    val leapG = div(year + 621, 4) -
        div((div(year + 621, 100) + 1) * 3, 4) - 150

    val march = 20 + leapJ - leapG
    val next = g2d(year + 621, 3, march) + 365

    return d2j(next).first != year
}

private fun todayJalali(): String {
    val today = java.time.LocalDate.now()
    val j = d2j(g2d(today.year, today.monthValue, today.dayOfMonth))
    return "%04d/%02d/%02d".format(j.first, j.second, j.third)
}

@Composable
private fun PersianDatePickerDialog(
    initialDate: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val parts = initialDate.split("/")
    val initialYear = parts.getOrNull(0)?.toIntOrNull() ?: 1405
    val initialMonth = parts.getOrNull(1)?.toIntOrNull() ?: 1
    val initialDay = parts.getOrNull(2)?.toIntOrNull() ?: 1

    var year by remember { mutableIntStateOf(initialYear) }
    var month by remember { mutableIntStateOf(initialMonth) }

    val monthNames = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر",
        "مرداد", "شهریور", "مهر", "آبان",
        "آذر", "دی", "بهمن", "اسفند"
    )

    val monthDays = when {
        month <= 6 -> 31
        month <= 11 -> 30
        isJalaliLeap(year) -> 30
        else -> 29
    }

    val firstDay = java.time.LocalDate.ofEpochDay(
        (j2d(year, month, 1) - 2440588).toLong()
    ).dayOfWeek.value.let { (it + 1) % 7 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب تاریخ شمسی") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        if (month == 1) {
                            month = 12
                            year--
                        } else {
                            month--
                        }
                    }) {
                        Text("ماه قبل")
                    }

                    Text(
                        "${monthNames[month - 1]} $year",
                        fontWeight = FontWeight.Bold
                    )

                    TextButton(onClick = {
                        if (month == 12) {
                            month = 1
                            year++
                        } else {
                            month++
                        }
                    }) {
                        Text("ماه بعد")
                    }
                }

                val weekdays = listOf(
                    "ش", "ی", "د", "س", "چ", "پ", "ج"
                )

                Row {
                    weekdays.forEach {
                        Box(
                            Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(it, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                for (week in 0 until 6) {
                    Row {
                        for (dayOfWeek in 0 until 7) {
                            val day = week * 7 + dayOfWeek - firstDay + 1

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (day in 1..monthDays) {
                                    TextButton(
                                        onClick = {
                                            onSelect(
                                                "%04d/%02d/%02d".format(
                                                    year, month, day
                                                )
                                            )
                                        },
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text(
                                            day.toString(),
                                            fontWeight = if (
                                                year == initialYear &&
                                                month == initialMonth &&
                                                day == initialDay
                                            ) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Normal
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن")
            }
        }
    )
}
@Composable
private fun AddPaymentDialog(
    worker: Worker,
    onDismiss: () -> Unit,
    onSave: (Payment) -> Unit,
    initialPayment: Payment? = null
) {
    BackHandler(enabled = true) { /* Keep form open; system IME handles keyboard dismissal first. */ }

    var date by remember(initialPayment?.id) { mutableStateOf(initialPayment?.dateJalali ?: todayJalali()) }
    var showDatePicker by remember { mutableStateOf(false) }

    var amount by remember(initialPayment?.id) { mutableStateOf(initialPayment?.amount?.toString() ?: "") }
    var method by remember(initialPayment?.id) { mutableStateOf(initialPayment?.method ?: "انتقال بانکی") }
    var tracking by remember(initialPayment?.id) { mutableStateOf(initialPayment?.trackingCode ?: "") }
    var note by remember(initialPayment?.id) { mutableStateOf(initialPayment?.note ?: "") }
    var receiptUri by remember(initialPayment?.id) { mutableStateOf(initialPayment?.receiptUri ?: "") }
    val context = LocalContext.current
    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) { }
            receiptUri = uri.toString()
        }
    }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        title = {
            Text(if (initialPayment == null) "ثبت پرداخت" else "ویرایش پرداخت")
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 470.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        "${worker.firstName} ${worker.lastName}",
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("تاریخ شمسی") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                item {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("انتخاب تاریخ از تقویم")
                    }
                }

                item {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("مبلغ پرداخت (تومان)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        ),
                        singleLine = true
                    )
                }

                item {
                    Text("روش پرداخت")
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = method == "انتقال بانکی",
                            onClick = { method = "انتقال بانکی" }
                        )
                        Text("بانکی")

                        RadioButton(
                            selected = method == "نقدی",
                            onClick = { method = "نقدی" }
                        )
                        Text("نقدی")
                    }
                }

                if (method == "انتقال بانکی") {
                    item {
                        OutlinedTextField(
                            value = tracking,
                            onValueChange = { tracking = it },
                            label = { Text("کد پیگیری بانکی") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }

                item {
                    Text("تصویر رسید واریز", fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = { receiptPicker.launch(arrayOf("image/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (receiptUri.isBlank()) "انتخاب تصویر رسید از گوشی" else "تغییر تصویر رسید")
                    }
                    if (receiptUri.isNotBlank()) {
                        AsyncImage(
                            model = Uri.parse(receiptUri),
                            contentDescription = "تصویر رسید واریز",
                            modifier = Modifier.fillMaxWidth().heightIn(max = 190.dp),
                            contentScale = ContentScale.Fit
                        )
                        TextButton(onClick = { receiptUri = "" }) { Text("حذف تصویر رسید") }
                    }
                }

                item {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("توضیحات") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }

                if (error.isNotBlank()) {
                    item {
                        Text(error, color = Red)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val d = date.toEnglishDigits().trim()
                    val a = amount.toEnglishDigits().toLongOrNull()

                    val validDate = Regex(
                        "^14\\d{2}/(0[1-9]|1[0-2])/(0[1-9]|[12]\\d|3[01])$"
                    ).matches(d)

                    when {
                        !validDate ->
                            error = "تاریخ شمسی را صحیح وارد کنید."

                        a == null || a <= 0L ->
                            error = "مبلغ پرداخت معتبر نیست."

                        method == "انتقال بانکی" && tracking.isBlank() ->
                            error = "کد پیگیری بانکی را وارد کنید."

                        else -> {
                            onSave(
                                Payment(
                                    id = initialPayment?.id ?: 0L,
                                    workerId = worker.id,
                                    dateJalali = d,
                                    amount = a,
                                    method = method,
                                    trackingCode = tracking.trim(),
                                    note = note.trim(),
                                    createdAt = initialPayment?.createdAt ?: System.currentTimeMillis(),
                                    receiptUri = receiptUri
                                )
                            )
                        }
                    }
                }
            ) {
                Text(if (initialPayment == null) "ثبت پرداخت" else "ذخیره تغییرات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )

    if (showDatePicker) {
        PersianDatePickerDialog(
            initialDate = date,
            onDismiss = {
                showDatePicker = false
            },
            onSelect = {
                date = it
                showDatePicker = false
            }
        )
    }
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Image(
                painter = painterResource(R.drawable.karfarma_logo),
                contentDescription = "لوگوی کارفرما",
                modifier = Modifier.size(76.dp)
            )
        },
        title = {
            Text("درباره کارفرما MBI")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("سامانه جامع مدیریت کارگاه", color = Purple, fontWeight = FontWeight.Bold)
                Text(
                    "کارفرما MBI ابزاری برای مدیریت یکپارچه نیروی انسانی، امور مالی و تجهیزات کارگاه است."
                )
                HorizontalDivider()
                Text("امکانات برنامه", fontWeight = FontWeight.Bold, color = Navy)
                Text(
                    "• ثبت، ویرایش و مدیریت پرونده کارگران؛ شامل اطلاعات فردی، تماس، مهارت، وضعیت بیمه و مدارک"
                )
                Text(
                    "• ثبت کارکرد روزانه به‌صورت تمام‌وقت، نیمه‌وقت و ساعتی، محاسبه دستمزد و اضافه‌کاری"
                )
                Text(
                    "• مدیریت سوابق مالی شامل پرداخت نقدی و بانکی، مساعده و ثبت تصویر رسید پرداخت"
                )
                Text(
                    "• تهیه گزارش‌های تفصیلی هر کارگر و گزارش تجمیعی کارگاه، همراه با خروجی PDF"
                )
                Text(
                    "• مدیریت انبار ابزار و تجهیزات، ثبت ورود و خروج و پیگیری موجودی"
                )
                Text(
                    "• نمایش نام و نشان کارگاه و داشبورد خلاصه کارکرد، وضعیت مالی و انبار"
                )
                Text(
                    "• تهیه نسخه پشتیبان و بازیابی اطلاعات برای حفاظت از داده‌های کارگاه"
                )
                HorizontalDivider()
                Text(
                    "اطلاعات برنامه به‌صورت محلی روی دستگاه نگهداری می‌شود. برای جلوگیری از ازدست‌رفتن اطلاعات، نسخه پشتیبان تهیه و در محل امن نگهداری کنید.",
                    color = GrayText,
                    style = MaterialTheme.typography.bodySmall
                )
                HorizontalDivider()
                Text("© @Izadimbi", fontWeight = FontWeight.Bold)
                Text("تمام حقوق محفوظ است.")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن")
            }
        }
    )
}


@Composable
private fun WorkshopSettingsDialog(
    workshopName: String,
    workshopLogoUri: String,
    onNameChange: (String) -> Unit,
    onChooseLogo: () -> Unit,
    onRemoveLogo: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("اطلاعات کارگاه", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (workshopLogoUri.isNotBlank()) {
                    AsyncImage(
                        model = Uri.parse(workshopLogoUri),
                        contentDescription = "پیش‌نمایش لوگوی کارگاه",
                        modifier = Modifier
                            .size(104.dp)
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.karfarma_logo),
                        contentDescription = "لوگوی پیش‌فرض",
                        modifier = Modifier
                            .size(88.dp)
                            .align(Alignment.CenterHorizontally),
                        contentScale = ContentScale.Fit
                    )
                }
                OutlinedTextField(
                    value = workshopName,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("نام کارگاه") },
                    placeholder = { Text("مثلاً کارگاه ساختمانی ایزدی") }
                )
                OutlinedButton(
                    onClick = onChooseLogo,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("انتخاب یا تغییر لوگو از گوشی") }
                if (workshopLogoUri.isNotBlank()) {
                    TextButton(
                        onClick = onRemoveLogo,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) { Text("حذف لوگوی اختصاصی") }
                }
                Text(
                    "نام و لوگوی ثبت‌شده در گوشی ذخیره می‌شوند و در سربرگ صفحه اصلی نمایش داده خواهند شد.",
                    color = GrayText,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("ذخیره و بستن") }
        }
    )
}

@Composable
private fun SettingsDialog(
    themeMode: String,
    accentColor: String,
    onThemeModeChange: (String) -> Unit,
    onAccentColorChange: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("تنظیمات برنامه", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("حالت نمایش", fontWeight = FontWeight.Bold)

                listOf(
                    "SYSTEM" to "مطابق تنظیمات گوشی",
                    "LIGHT" to "حالت روز",
                    "DARK" to "حالت شب"
                ).forEach { (value, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = themeMode == value,
                            onClick = { onThemeModeChange(value) }
                        )
                        Text(label)
                    }
                }

                HorizontalDivider()

                Text("رنگ اصلی برنامه", fontWeight = FontWeight.Bold)

                listOf(
                    "PURPLE" to "بنفش",
                    "BLUE" to "آبی",
                    "GREEN" to "سبز",
                    "TEAL" to "فیروزه‌ای",
                    "BURGUNDY" to "زرشکی"
                ).forEach { (value, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = accentColor == value,
                            onClick = { onAccentColorChange(value) }
                        )
                        Text(label)
                    }
                }

                Text(
                    "انتخاب‌ها به صورت خودکار ذخیره می‌شوند.",
                    color = GrayText,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن")
            }
        }
    )
}
@Composable
private fun AddWorkEntryDialog(
    worker: Worker,
    onDismiss: () -> Unit,
    onSave: (WorkEntry) -> Unit,
    initialEntry: WorkEntry? = null
) {
    var date by remember(initialEntry?.id) { mutableStateOf(initialEntry?.dateJalali ?: todayJalali()) }
    var showDatePicker by remember { mutableStateOf(false) }

    var regularHours by remember(initialEntry?.id) { mutableStateOf(((initialEntry?.regularMinutes ?: 480) / 60).toString()) }
    var regularMinutes by remember(initialEntry?.id) { mutableStateOf(((initialEntry?.regularMinutes ?: 480) % 60).toString()) }
    var workType by remember(initialEntry?.id) {
        mutableStateOf(when (initialEntry?.regularMinutes ?: 480) {
            480 -> "FULL"
            240 -> "HALF"
            else -> "HOURLY"
        })
    }
    var extraHours by remember(initialEntry?.id) { mutableStateOf(((initialEntry?.overtimeMinutes ?: 0) / 60).toString()) }
    var extraMinutes by remember(initialEntry?.id) { mutableStateOf(((initialEntry?.overtimeMinutes ?: 0) % 60).toString()) }

    var rate by remember(initialEntry?.id) {
        mutableStateOf((initialEntry?.overtimeHourlyRateSnapshot ?: worker.defaultOvertimeHourlyRate).toString())
    }

    var note by remember(initialEntry?.id) { mutableStateOf(initialEntry?.note ?: "") }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("ثبت کارکرد روزانه")
        },
        text = {
            LazyColumn(
                Modifier.heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("تاریخ شمسی") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                item {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("انتخاب تاریخ از تقویم")
                    }
                }

                item {
                    Text("نوع کارکرد روزانه", fontWeight = FontWeight.Bold)
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = workType == "FULL", onClick = {
                                workType = "FULL"; regularHours = "8"; regularMinutes = "0"
                            })
                            Text("روز کامل (۸ ساعت)")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = workType == "HALF", onClick = {
                                workType = "HALF"; regularHours = "4"; regularMinutes = "0"
                            })
                            Text("نیم‌روز (۴ ساعت)")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = workType == "HOURLY", onClick = {
                                workType = "HOURLY"
                                if (regularHours == "8" && regularMinutes == "0" || regularHours == "4" && regularMinutes == "0") {
                                    regularHours = "1"; regularMinutes = "0"
                                }
                            })
                            Text("کارکرد ساعتی")
                        }
                    }
                }

                item {
                    Text("ساعات کار عادی (حداکثر ۸ ساعت)")
                }

                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = regularHours,
                            onValueChange = { regularHours = it },
                            label = { Text("ساعت") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number
                            )
                        )

                        OutlinedTextField(
                            value = regularMinutes,
                            onValueChange = { regularMinutes = it },
                            label = { Text("دقیقه") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number
                            )
                        )
                    }
                }

                item {
                    Text("اضافه‌کاری")
                }

                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = extraHours,
                            onValueChange = { extraHours = it },
                            label = { Text("ساعت") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number
                            )
                        )

                        OutlinedTextField(
                            value = extraMinutes,
                            onValueChange = { extraMinutes = it },
                            label = { Text("دقیقه") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number
                            )
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = rate,
                        onValueChange = { rate = it },
                        label = { Text("نرخ اضافه‌کاری ساعتی") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        )
                    )
                }

                item {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("شرح مختصر فعالیت روزانه (اختیاری)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (error.isNotBlank()) {
                    item {
                        Text(error, color = Red)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val d = date.toEnglishDigits().trim()
                    val rh = regularHours.toEnglishDigits().toIntOrNull()
                    val rm = regularMinutes.toEnglishDigits().toIntOrNull()
                    val eh = extraHours.toEnglishDigits().toIntOrNull()
                    val em = extraMinutes.toEnglishDigits().toIntOrNull()
                    val hourly = rate.toEnglishDigits().toLongOrNull()

                    val validDate = Regex(
                        "^14\\d{2}/(0[1-9]|1[0-2])/(0[1-9]|[12]\\d|3[01])$"
                    ).matches(d)

                    when {
                        !validDate ->
                            error = "تاریخ را صحیح وارد کنید."

                        rh == null || rm == null ||
                            eh == null || em == null || hourly == null ->
                            error = "مقادیر ساعت، دقیقه و نرخ صحیح نیست."

                        rh < 0 || rm !in 0..59 ||
                            eh < 0 || em !in 0..59 || hourly < 0 ->
                            error = "مقادیر نامعتبر است."

                        rh * 60 + rm > 480 ->
                            error = "کار عادی بیشتر از ۸ ساعت مجاز نیست."

                        else -> {
                            val normal = rh * 60 + rm
                            val extra = eh * 60 + em

                            onSave(
                                WorkEntry(
                                    id = initialEntry?.id ?: 0L,
                                    workerId = worker.id,
                                    dateJalali = d,
                                    regularMinutes = normal,
                                    overtimeMinutes = extra,
                                    dailyWageSnapshot = worker.dailyWage,
                                    overtimeHourlyRateSnapshot = hourly,
                                    regularAmount =
                                        worker.dailyWage * normal / 480L,
                                    overtimeAmount =
                                        hourly * extra / 60L,
                                    note = note.trim(),
                                    createdAt = initialEntry?.createdAt ?: System.currentTimeMillis()
                                )
                            )
                        }
                    }
                }
            ) {
                Text(if (initialEntry == null) "ذخیره کارکرد" else "ذخیره تغییرات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )

    if (showDatePicker) {
        PersianDatePickerDialog(
            initialDate = date,
            onDismiss = {
                showDatePicker = false
            },
            onSelect = {
                date = it
                showDatePicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkerMediaDialog(
    worker: Worker,
    dao: AppDao,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val documents by dao.observeWorkerDocuments(worker.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) { }
            scope.launch {
                dao.updateWorker(worker.copy(photoUri = uri.toString()))
            }
        }
    }

    val camera = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            val file = File(context.filesDir, "worker_${worker.id}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)
            }
            scope.launch {
                dao.updateWorker(worker.copy(photoUri = Uri.fromFile(file).toString()))
            }
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) { }
            scope.launch {
                dao.insertWorkerDocument(
                    WorkerDocument(
                        workerId = worker.id,
                        title = "مدرک پرونده",
                        uri = uri.toString()
                    )
                )
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("عکس و مدارک کارگر") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    if (worker.photoUri.isNotBlank()) {
                        AsyncImage(
                            model = worker.photoUri,
                            contentDescription = "تصویر پروفایل",
                            modifier = Modifier.fillMaxWidth().height(170.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text("برای این کارگر هنوز عکسی ثبت نشده است.")
                    }
                }
                item {
                    Button(
                        onClick = { photoPicker.launch(arrayOf("image/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("انتخاب عکس از گوشی") }
                }
                item {
                    OutlinedButton(
                        onClick = { camera.launch(null) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("گرفتن عکس با دوربین") }
                }
                item {
                    OutlinedButton(
                        onClick = { documentPicker.launch(arrayOf("application/pdf", "image/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("افزودن کارت ملی، شناسنامه یا مدرک") }
                }
                item {
                    Text("مدارک ذخیره‌شده", fontWeight = FontWeight.Bold)
                }
                if (documents.isEmpty()) {
                    item { Text("مدرکی ثبت نشده است.") }
                } else {
                    items(documents, key = { it.id }) { document ->
                        Card(colors = CardDefaults.cardColors(containerColor = Background)) {
                            Row(
                                Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(document.title, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    val uri = Uri.parse(document.uri)
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, context.contentResolver.getType(uri))
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    try { context.startActivity(intent) } catch (_: Exception) { }
                                }) { Text("مشاهده") }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}

@Composable
private fun AddAdvanceDialog(
    worker: Worker,
    onDismiss: () -> Unit,
    onSave: (WorkerAdvance) -> Unit,
    initialAdvance: WorkerAdvance? = null
) {
    var date by remember(initialAdvance?.id) { mutableStateOf(initialAdvance?.dateJalali ?: todayJalali()) }
    var amount by remember(initialAdvance?.id) { mutableStateOf(initialAdvance?.amount?.toString() ?: "") }
    var dueDate by remember(initialAdvance?.id) { mutableStateOf(initialAdvance?.dueDateJalali ?: "") }
    var note by remember(initialAdvance?.id) { mutableStateOf(initialAdvance?.note ?: "") }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialAdvance == null) "ثبت مساعده کارگر" else "ویرایش مساعده") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${worker.firstName} ${worker.lastName}")
                OutlinedTextField(
                    value = date, onValueChange = { date = it },
                    label = { Text("تاریخ پرداخت مساعده (شمسی)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it },
                    label = { Text("مبلغ مساعده (تومان)") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = dueDate, onValueChange = { dueDate = it },
                    label = { Text("مهلت تسویه (شمسی، اختیاری)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text("توضیحات (اختیاری)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (error.isNotBlank()) Text(error, color = Red)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val normalizedDate = date.toEnglishDigits().trim()
                val normalizedDueDate = dueDate.toEnglishDigits().trim()
                val value = amount.toEnglishDigits().toLongOrNull()
                val datePattern = Regex("^14\\d{2}/(0[1-9]|1[0-2])/(0[1-9]|[12]\\d|3[01])$")
                when {
                    !datePattern.matches(normalizedDate) ->
                        error = "تاریخ مساعده را به شکل ۱۴۰۵/۰۱/۰۱ وارد کنید."
                    value == null || value <= 0L ->
                        error = "مبلغ مساعده باید بیشتر از صفر باشد."
                    normalizedDueDate.isNotBlank() && !datePattern.matches(normalizedDueDate) ->
                        error = "مهلت تسویه را صحیح وارد کنید."
                    else -> onSave(
                        WorkerAdvance(
                            id = initialAdvance?.id ?: 0L,
                            workerId = worker.id,
                            dateJalali = normalizedDate,
                            amount = value,
                            dueDateJalali = normalizedDueDate,
                            note = note.trim(),
                            createdAt = initialAdvance?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                }
            }) { Text(if (initialAdvance == null) "ثبت مساعده" else "ذخیره تغییرات") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun PaymentHistoryDialog(
    workerId: Long,
    dao: AppDao,
    onEdit: (Payment) -> Unit,
    onDismiss: () -> Unit
) {
    val payments by dao.observePayments(workerId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("سوابق پرداخت")
        },
        text = {
            if (payments.isEmpty()) {
                Text("پرداختی ثبت نشده است.")
            } else {
                LazyColumn(
                    Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(payments, key = { it.id }) { p ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = Background
                            )
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(
                                    p.dateJalali,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("مبلغ: ${money(p.amount)} تومان")
                                Text("روش پرداخت: ${p.method}")

                                if (p.trackingCode.isNotBlank()) {
                                    Text("کد پیگیری: ${p.trackingCode}")
                                }

                                if (p.note.isNotBlank()) {
                                    Text("توضیحات: ${p.note}")
                                }
                                if (p.receiptUri.isNotBlank()) {
                                    Text("تصویر رسید واریز", color = Purple, fontWeight = FontWeight.Bold)
                                    AsyncImage(
                                        model = Uri.parse(p.receiptUri),
                                        contentDescription = "تصویر رسید پرداخت",
                                        modifier = Modifier.fillMaxWidth().heightIn(max = 210.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportsDialog(
    workers: List<Worker>,
    dao: AppDao,
    onDismiss: () -> Unit
) {
    val entries by dao.observeAllWorkEntries().collectAsStateWithLifecycle(initialValue = emptyList())
    val payments by dao.observeAllPayments().collectAsStateWithLifecycle(initialValue = emptyList())
    val advances by dao.observeAllAdvances().collectAsStateWithLifecycle(initialValue = emptyList())
    var fromDate by remember { mutableStateOf("1405/01/01") }
    var toDate by remember { mutableStateOf("1405/12/29") }
    var selectedWorker by remember { mutableStateOf<Worker?>(null) }
    var error by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val from = fromDate.toEnglishDigits().trim()
            val to = toDate.toEnglishDigits().trim()
            val targetWorkers = selectedWorker?.let { listOf(it) } ?: workers
            val reportLines = buildList {
                add("## بازه گزارش: $from تا $to")
                add("## " + if (selectedWorker == null) "گزارش همه کارگران" else "گزارش کارگر: ${selectedWorker!!.firstName} ${selectedWorker!!.lastName}")
                targetWorkers.forEach { worker ->
                    add(" ")
                    add("## کارگر: ${worker.firstName} ${worker.lastName}")
                    add("تماس: ${worker.phone} | بیمه: ${if (worker.insured) "بیمه‌شده" else "فاقد بیمه"}")
                    add("تأهل: ${worker.maritalStatus} | فرزندان: ${worker.childrenCount}")
                    val we = entries.filter { it.workerId == worker.id && it.dateJalali.toEnglishDigits() >= from && it.dateJalali.toEnglishDigits() <= to }.sortedBy { it.dateJalali }
                    val wp = payments.filter { it.workerId == worker.id && it.dateJalali.toEnglishDigits() >= from && it.dateJalali.toEnglishDigits() <= to }.sortedBy { it.dateJalali }
                    val wa = advances.filter { it.workerId == worker.id && it.dateJalali.toEnglishDigits() >= from && it.dateJalali.toEnglishDigits() <= to }.sortedBy { it.dateJalali }
                    add("تعداد روزهای ثبت‌شده: ${we.size} | تعداد پرداخت‌ها: ${wp.size} | تعداد مساعده‌ها: ${wa.size}")
                    if (we.isEmpty() && wp.isEmpty() && wa.isEmpty()) add("در این بازه برای این کارگر رکوردی ثبت نشده است.")
                    we.forEach { e -> add("ROW|کارکرد ${e.dateJalali}: ${attendanceType(e.regularMinutes)}، معادل روز ${dayEquivalent(e.regularMinutes)}، عادی ${e.regularMinutes} دقیقه، اضافه‌کاری ${e.overtimeMinutes} دقیقه، مبلغ ${pdfMoney(e.regularAmount + e.overtimeAmount)} تومان") }
                    wp.forEach { p -> add("ROW|پرداخت ${p.dateJalali}: ${money(p.amount)} تومان، ${p.method}، پیگیری ${p.trackingCode}") }
                    wa.forEach { a -> add("ROW|مساعده ${a.dateJalali}: ${money(a.amount)} تومان، تسویه تا ${a.dueDateJalali}") }
                    val earned = we.sumOf { it.regularAmount + it.overtimeAmount }
                    val paid = wp.sumOf { it.amount }
                    val advance = wa.sumOf { it.amount }
                    add("TOTAL|دستمزد دوره: ${pdfMoney(earned)} تومان")
                    add("TOTAL|پرداخت دوره: ${pdfMoney(paid)} تومان")
                    add("TOTAL|مساعده دوره: ${pdfMoney(advance)} تومان")
                    add("TOTAL|مانده دوره: ${pdfMoney(earned - paid - advance)} تومان")
                }
                add("© @Izadimbi")
            }
            try {
                writePersianPdf(context, uri, "گزارش مالی کارگران", reportLines)
                Toast.makeText(context, "گزارش PDF با موفقیت ذخیره شد.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "خطا در ساخت گزارش: " + (e.message ?: "خطای نامشخص"), Toast.LENGTH_LONG).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("گزارش‌ها", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 540.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("گزارش تفصیلی بر اساس بازه تاریخ شمسی")
                    OutlinedTextField(
                        value = fromDate, onValueChange = { fromDate = it; error = "" },
                        label = { Text("از تاریخ") }, modifier = Modifier.fillMaxWidth(), singleLine = true
                    )
                    OutlinedTextField(
                        value = toDate, onValueChange = { toDate = it; error = "" },
                        label = { Text("تا تاریخ") }, modifier = Modifier.fillMaxWidth(), singleLine = true
                    )
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = selectedWorker?.let { "${it.firstName} ${it.lastName}" } ?: "همه کارگران",
                            onValueChange = {}, readOnly = true,
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            label = { Text("کارگر موردنظر") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            DropdownMenuItem(text = { Text("همه کارگران") }, onClick = { selectedWorker = null; expanded = false })
                            workers.forEach { worker ->
                                DropdownMenuItem(
                                    text = { Text("${worker.firstName} ${worker.lastName}") },
                                    onClick = { selectedWorker = worker; expanded = false }
                                )
                            }
                        }
                    }
                    if (error.isNotBlank()) Text(error, color = Red)
                }
                item {
                    Button(
                        onClick = {
                            val from = fromDate.toEnglishDigits().trim()
                            val to = toDate.toEnglishDigits().trim()
                            val pattern = Regex("^14\\d{2}/(0[1-9]|1[0-2])/(0[1-9]|[12]\\d|3[01])$")
                            when {
                                !pattern.matches(from) || !pattern.matches(to) -> error = "تاریخ‌ها را به شکل ۱۴۰۵/۰۱/۰۱ وارد کنید."
                                from > to -> error = "تاریخ شروع نباید بعد از تاریخ پایان باشد."
                                else -> pdfLauncher.launch(if (selectedWorker == null) "گزارش-همه-کارگران.pdf" else "گزارش-${selectedWorker!!.firstName}.pdf")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("دریافت گزارش PDF") }
                    Text(
                        "گزارش شامل مشخصات کارگر، کارکرد، پرداخت‌ها، مساعده‌ها و مانده حساب است.",
                        color = GrayText, style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}

@Composable
private fun FinanceOverviewDialog(
    workers: List<Worker>,
    dao: AppDao,
    onDismiss: () -> Unit
) {
    val entries by dao.observeAllWorkEntries()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val payments by dao.observeAllPayments()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val advances by dao.observeAllAdvances()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var fromDate by remember { mutableStateOf("1405/01/01") }
    var toDate by remember { mutableStateOf("1405/12/29") }
    val context = LocalContext.current
    val allWorkersPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val from = fromDate.toEnglishDigits().trim()
            val to = toDate.toEnglishDigits().trim()
            val reportLines = buildList {
                add("## بازه گزارش: $from تا $to")
                add("## تعداد کارگران: ${workers.size}")
                workers.forEach { worker ->
                    add(" ")
                    add("## کارگر: ${worker.firstName} ${worker.lastName}")
                    add("تماس: ${worker.phone} | بیمه: ${if (worker.insured) "بیمه‌شده" else "فاقد بیمه"}")
                    add("تأهل: ${worker.maritalStatus} | فرزندان: ${worker.childrenCount}")
                    val workerEntries = entries.filter { it.workerId == worker.id && it.dateJalali.toEnglishDigits() >= from && it.dateJalali.toEnglishDigits() <= to }.sortedBy { it.dateJalali }
                    val workerPayments = payments.filter { it.workerId == worker.id && it.dateJalali.toEnglishDigits() >= from && it.dateJalali.toEnglishDigits() <= to }.sortedBy { it.dateJalali }
                    val workerAdvances = advances.filter { it.workerId == worker.id && it.dateJalali.toEnglishDigits() >= from && it.dateJalali.toEnglishDigits() <= to }.sortedBy { it.dateJalali }
                    add("تعداد روزهای ثبت‌شده: ${workerEntries.size} | تعداد پرداخت‌ها: ${workerPayments.size} | تعداد مساعده‌ها: ${workerAdvances.size}")
                    if (workerEntries.isEmpty() && workerPayments.isEmpty() && workerAdvances.isEmpty()) add("در این بازه برای این کارگر رکوردی ثبت نشده است.")
                    workerEntries.forEach { e ->
                        add("ROW|کارکرد ${e.dateJalali}: عادی ${e.regularMinutes} دقیقه، اضافه‌کاری ${e.overtimeMinutes} دقیقه، مبلغ ${money(e.regularAmount + e.overtimeAmount)} تومان")
                    }
                    workerPayments.forEach { p ->
                        add("ROW|پرداخت ${p.dateJalali}: ${money(p.amount)} تومان، ${p.method}، پیگیری ${p.trackingCode}")
                    }
                    workerAdvances.forEach { a ->
                        add("ROW|مساعده ${a.dateJalali}: ${money(a.amount)} تومان، تسویه تا ${a.dueDateJalali}")
                    }
                    val earnedInRange = workerEntries.sumOf { it.regularAmount + it.overtimeAmount }
                    val paidInRange = workerPayments.sumOf { it.amount }
                    val advanceInRange = workerAdvances.sumOf { it.amount }
                    add("TOTAL|دستمزد دوره: ${pdfMoney(earnedInRange)} تومان")
                    add("TOTAL|پرداخت دوره: ${pdfMoney(paidInRange)} تومان")
                    add("TOTAL|مساعده دوره: ${pdfMoney(advanceInRange)} تومان")
                    add("TOTAL|مانده دوره: ${pdfMoney(earnedInRange - paidInRange - advanceInRange)} تومان")
                }
                add("© @Izadimbi")
            }
            try {
                writePersianPdf(context, uri, "گزارش مالی همه کارگران", reportLines)
                Toast.makeText(context, "گزارش PDF با موفقیت ذخیره شد.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "خطا در ساخت گزارش: " + (e.message ?: "خطای نامشخص"), Toast.LENGTH_LONG).show()
            }
        }
    }

    var selectedWorker by remember { mutableStateOf<Worker?>(null) }
    val scope = rememberCoroutineScope()

    val earnedMap = entries.groupBy { it.workerId }
        .mapValues { (_, list) ->
            list.sumOf { it.regularAmount + it.overtimeAmount }
        }

    val paidMap = payments.groupBy { it.workerId }
        .mapValues { (_, list) ->
            list.sumOf { it.amount }
        }

    val totalEarned = earnedMap.values.sum()
    val totalPaid = paidMap.values.sum()
    val advanceMap = advances.groupBy { it.workerId }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
    val totalAdvances = advances.sumOf { it.amount }
    val balance = totalEarned - totalPaid - totalAdvances

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("صورت‌حساب مالی کارگران", fontWeight = FontWeight.Bold)
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Navy
                        )
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Text(
                                "مجموع دستمزدها: ${money(totalEarned)} تومان",
                                color = White
                            )
                            Text(
                                "مجموع پرداخت‌ها: ${money(totalPaid)} تومان",
                                color = White
                            )
                            Text(
                                "مجموع مساعده‌ها: ${money(totalAdvances)} تومان",
                                color = White
                            )
                            HorizontalDivider(
                                color = White.copy(alpha = .3f)
                            )
                            Text(
                                if (balance >= 0)
                                    "مانده طلب کارگران: ${money(balance)} تومان"
                                else
                                    "اضافه‌پرداخت: ${money(-balance)} تومان",
                                color = White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                item {
                    Text(
                        "جدول مالی به تفکیک کارگر",
                        color = Purple,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (workers.isEmpty()) {
                    item {
                        Text("کارگری ثبت نشده است.")
                    }
                }

                items(workers, key = { it.id }) { worker ->
                    val earned = earnedMap[worker.id] ?: 0L
                    val paid = paidMap[worker.id] ?: 0L
                    val advance = advanceMap[worker.id] ?: 0L
                    val remaining = earned - paid - advance

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Background
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "${worker.firstName} ${worker.lastName}",
                                color = Navy,
                                fontWeight = FontWeight.Bold
                            )

                            Text("مجموع دستمزد: ${money(earned)} تومان")
                            Text("مجموع پرداخت: ${money(paid)} تومان")
                            Text("مجموع مساعده: ${money(advance)} تومان")

                            Text(
                                if (remaining > 0)
                                    "طلب کارگر: ${money(remaining)} تومان"
                                else if (remaining < 0)
                                    "بدهکاری کارگر: ${money(-remaining)} تومان"
                                else
                                    "حساب تسویه شده است",
                                color = when {
                                    remaining > 0 -> Red
                                    remaining < 0 -> Green
                                    else -> GrayText
                                },
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        selectedWorker = worker
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("ثبت پرداخت")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن")
            }
        }
    )

    selectedWorker?.let { worker ->
        AddPaymentDialog(
            worker = worker,
            onDismiss = {
                selectedWorker = null
            },
            onSave = { payment ->
                scope.launch {
                    dao.insertPayment(payment)
                    selectedWorker = null
                }
            }
        )
    }
}


@Composable
private fun EquipmentInventoryDialog(
    dao: AppDao,
    onDismiss: () -> Unit
) {
    val items by dao.observeEquipmentItems().collectAsStateWithLifecycle(initialValue = emptyList())
    val movements by dao.observeEquipmentMovements().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var movementTarget by remember { mutableStateOf<EquipmentItem?>(null) }
    var movementType by remember { mutableStateOf("OUT") }
    var showHistory by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انبار تجهیزات کارگاه", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showAdd = true }, modifier = Modifier.weight(1f)) {
                        Text("ثبت وسیله جدید")
                    }
                    OutlinedButton(onClick = { showHistory = !showHistory }, modifier = Modifier.weight(1f)) {
                        Text(if (showHistory) "فهرست موجودی" else "سوابق ورود و خروج")
                    }
                }
                if (showHistory) {
                    if (movements.isEmpty()) {
                        Text("هنوز ورود یا خروجی ثبت نشده است.", color = GrayText)
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 390.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            items(movements, key = { it.id }) { movement ->
                                val itemName = items.firstOrNull { it.id == movement.equipmentId }?.name ?: "وسیله حذف‌شده"
                                Card(colors = CardDefaults.cardColors(containerColor = Background)) {
                                    Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                        Text(itemName, fontWeight = FontWeight.Bold, color = Navy)
                                        Text(
                                            "${if (movement.movementType == "IN") "ورود" else "خروج"}: ${movement.quantity} | تاریخ: ${movement.dateJalali}",
                                            color = if (movement.movementType == "IN") Green else Red
                                        )
                                        if (movement.receiver.isNotBlank()) Text("تحویل‌گیرنده: ${movement.receiver}")
                                        if (movement.reason.isNotBlank()) Text("علت: ${movement.reason}")
                                        if (movement.note.isNotBlank()) Text("توضیحات: ${movement.note}")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (items.isEmpty()) {
                        Text("هنوز وسیله‌ای در انبار ثبت نشده است.", color = GrayText)
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 390.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(items, key = { it.id }) { item ->
                                Card(colors = CardDefaults.cardColors(containerColor = Background)) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(item.name, fontWeight = FontWeight.Bold, color = Navy)
                                        Text("دسته: ${item.category.ifBlank { "عمومی" }} | موجودی: ${item.quantity} ${item.unit}")
                                        if (item.minimumQuantity > 0) {
                                            Text(
                                                if (item.quantity <= item.minimumQuantity) "هشدار: موجودی به حداقل رسیده است" else "حداقل موجودی: ${item.minimumQuantity}",
                                                color = if (item.quantity <= item.minimumQuantity) Red else GrayText
                                            )
                                        }
                                        if (item.description.isNotBlank()) Text(item.description, color = GrayText)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { movementTarget = item; movementType = "IN" }, modifier = Modifier.weight(1f)) {
                                                Text("ثبت ورود")
                                            }
                                            Button(onClick = { movementTarget = item; movementType = "OUT" }, modifier = Modifier.weight(1f), enabled = item.quantity > 0) {
                                                Text("ثبت خروج")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )

    if (showAdd) {
        AddEquipmentDialog(
            onDismiss = { showAdd = false },
            onSave = { item ->
                scope.launch { dao.insertEquipmentItem(item) }
                showAdd = false
            }
        )
    }
    movementTarget?.let { item ->
        EquipmentMovementDialog(
            item = item,
            movementType = movementType,
            onDismiss = { movementTarget = null },
            onSave = { movement ->
                scope.launch {
                    val delta = if (movement.movementType == "IN") movement.quantity else -movement.quantity
                    val changed = dao.changeEquipmentQuantity(item.id, delta)
                    if (changed > 0) dao.insertEquipmentMovement(movement)
                }
                movementTarget = null
            }
        )
    }
}

@Composable
private fun AddEquipmentDialog(
    onDismiss: () -> Unit,
    onSave: (EquipmentItem) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("عدد") }
    var quantity by remember { mutableStateOf("0") }
    var minimum by remember { mutableStateOf("0") }
    var description by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت وسیله یا تجهیزات") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("نام وسیله *") }, singleLine = true)
                OutlinedTextField(category, { category = it }, label = { Text("دسته‌بندی") }, singleLine = true)
                OutlinedTextField(unit, { unit = it }, label = { Text("واحد شمارش (عدد، متر، بسته و...)") }, singleLine = true)
                OutlinedTextField(quantity, { quantity = it.toEnglishDigits().filter(Char::isDigit) }, label = { Text("موجودی اولیه") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(minimum, { minimum = it.toEnglishDigits().filter(Char::isDigit) }, label = { Text("حداقل موجودی برای هشدار") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("مشخصات و توضیحات") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) onSave(
                    EquipmentItem(
                        name = name.trim(),
                        category = category.trim(),
                        unit = unit.trim().ifBlank { "عدد" },
                        quantity = quantity.toIntOrNull() ?: 0,
                        minimumQuantity = minimum.toIntOrNull() ?: 0,
                        description = description.trim()
                    )
                )
            }, enabled = name.isNotBlank()) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun EquipmentMovementDialog(
    item: EquipmentItem,
    movementType: String,
    onDismiss: () -> Unit,
    onSave: (EquipmentMovement) -> Unit
) {
    var quantity by remember { mutableStateOf("1") }
    var date by remember { mutableStateOf(todayJalali()) }
    var receiver by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val amount = quantity.toEnglishDigits().toIntOrNull() ?: 0
    val isOut = movementType == "OUT"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isOut) "ثبت خروج از انبار" else "ثبت ورود به انبار") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("وسیله: ${item.name} | موجودی فعلی: ${item.quantity} ${item.unit}", fontWeight = FontWeight.Bold)
                OutlinedTextField(quantity, { quantity = it.toEnglishDigits().filter(Char::isDigit) }, label = { Text("تعداد *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(date, { date = it }, label = { Text("تاریخ شمسی") }, singleLine = true)
                if (isOut) {
                    OutlinedTextField(receiver, { receiver = it }, label = { Text("نام تحویل‌گیرنده") }, singleLine = true)
                    OutlinedTextField(reason, { reason = it }, label = { Text("علت خروج / محل مصرف") }, singleLine = true)
                } else {
                    OutlinedTextField(receiver, { receiver = it }, label = { Text("تحویل‌دهنده / تأمین‌کننده") }, singleLine = true)
                    OutlinedTextField(reason, { reason = it }, label = { Text("علت ورود") }, singleLine = true)
                }
                OutlinedTextField(note, { note = it }, label = { Text("توضیحات") }, minLines = 2)
                if (isOut && amount > item.quantity) Text("تعداد خروج نباید از موجودی بیشتر باشد.", color = Red)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        EquipmentMovement(
                            equipmentId = item.id,
                            movementType = movementType,
                            quantity = amount,
                            dateJalali = date.trim(),
                            receiver = receiver.trim(),
                            reason = reason.trim(),
                            note = note.trim()
                        )
                    )
                },
                enabled = amount > 0 && date.isNotBlank() && (!isOut || amount <= item.quantity)
            ) { Text("ثبت نهایی") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
