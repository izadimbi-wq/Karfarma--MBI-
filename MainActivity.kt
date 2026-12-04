
package com.izadimbi.karfarma

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.izadimbi.karfarma.data.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private val Navy = Color(0xFF202B50)
private val Purple = Color(0xFF6555A5)
private val Background = Color(0xFFF6F5FA)
private val SoftPurple = Color(0xFFEDE9F8)
private val Green = Color(0xFF25856C)
private val GrayText = Color(0xFF77798A)
private val White = Color(0xFFFFFFFF)

private fun money(value: Long): String =
    NumberFormat.getNumberInstance(Locale("fa", "IR")).format(value)

class MainActivity : ComponentActivity() {

    private val dao by lazy { AppDatabase.get(this).dao() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Purple,
                    secondary = Green,
                    background = Background,
                    surface = White,
                    onSurface = Navy
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Background
                ) {
                    HomeScreen(
                        dao = dao,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    dao: AppDao,
    onInsert: (Worker) -> Unit
) {
    val workers by dao.observeWorkers()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var showAdd by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Worker?>(null) }

    val activeCount = workers.count { it.active }

    Scaffold(
        containerColor = Background,

        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(
                                id = R.drawable.karfarma_logo
                            ),
                            contentDescription = "لوگوی کارفرما",
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Fit
                        )

                        Column {
                            Text(
                                "کارفرما MBI",
                                color = Navy,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge
                            )

                            Text(
                                "سامانه مدیریت کارگران",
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

        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                containerColor = Purple,
                contentColor = White,
                shape = RoundedCornerShape(16.dp),
                text = {
                    Text(
                        "افزودن کارگر",
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),

            contentPadding = PaddingValues(
                horizontal = 18.dp,
                vertical = 14.dp
            ),

            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Navy
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),

                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "خوش آمدید",
                            color = Color.White.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.labelLarge
                        )

                        Text(
                            "مدیریت هوشمند\nکارگران",
                            color = White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Text(
                            "اطلاعات و سوابق کاری را به آسانی مدیریت کنید.",
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Text(
                            "اطلاعات به صورت محلی روی دستگاه ذخیره می‌شود.",
                            color = Color.White.copy(alpha = 0.65f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryCard(
                        modifier = Modifier.weight(1f),
                        title = "کل کارگران",
                        value = money(workers.size.toLong()),
                        accent = Purple
                    )

                    SummaryCard(
                        modifier = Modifier.weight(1f),
                        title = "کارگران فعال",
                        value = money(activeCount.toLong()),
                        accent = Green
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "فهرست کارگران",
                            color = Navy,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )

                        Text(
                            "برای مشاهده اطلاعات، کارگر را انتخاب کنید.",
                            color = GrayText,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Surface(
                        color = SoftPurple,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            "$activeCount فعال",
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 7.dp
                            ),
                            color = Purple,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            if (workers.isEmpty()) {

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = White
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),

                            horizontalAlignment = Alignment.CenterHorizontally,

                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "هنوز کارگری ثبت نشده است",
                                color = Navy,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                "برای شروع، اولین کارگر را اضافه کنید.",
                                color = GrayText
                            )

                            Button(
                                onClick = { showAdd = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Purple
                                )
                            ) {
                                Text("ثبت اولین کارگر")
                            }
                        }
                    }
                }

            } else {

                items(
                    items = workers,
                    key = { it.id }
                ) { worker ->

                    Card(
                        onClick = { selected = worker },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = White
                        ),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 2.dp
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),

                            verticalAlignment = Alignment.CenterVertically,

                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {

                            Surface(
                                modifier = Modifier.size(52.dp),
                                shape = CircleShape,
                                color = SoftPurple
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        worker.firstName.take(1),
                                        color = Purple,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    "${worker.firstName} ${worker.lastName}",
                                    color = Navy,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text(
                                    "دستمزد روزانه: ${money(worker.dailyWage)} تومان",
                                    color = GrayText,
                                    style = MaterialTheme.typography.bodySmall
                                )

                                Surface(
                                    color = if (worker.active)
                                        Color(0xFFE4F4ED)
                                    else
                                        Color(0xFFF0EFF3),

                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        if (worker.active) "فعال" else "غیرفعال",
                                        modifier = Modifier.padding(
                                            horizontal = 11.dp,
                                            vertical = 4.dp
                                        ),
                                        color = if (worker.active) Green else GrayText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Text(
                                "مشاهده",
                                color = Purple,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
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

    selected?.let { worker ->
        WorkerDetailsDialog(
            worker = worker,
            dao = dao,
            onDismiss = { selected = null }
        )
    }
}

@Composable
private fun SummaryCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    accent: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(17.dp),

            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(accent)
            )

            Text(
                value,
                color = Navy,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall
            )

            Text(
                title,
                color = GrayText,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun AddWorkerDialog(
    onDismiss: () -> Unit,
    onSave: (Worker) -> Unit
) {
    var first by remember { mutableStateOf("") }
    var last by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("") }
    var card by remember { mutableStateOf("") }
    var skills by remember { mutableStateOf("") }
    var wage by remember { mutableStateOf("") }
    var overtime by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text(
                "ثبت کارگر جدید",
                fontWeight = FontWeight.Bold
            )
        },

        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutlinedTextField(
                        first,
                        { first = it },
                        label = { Text("نام") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        last,
                        { last = it },
                        label = { Text("نام خانوادگی") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        phone,
                        { phone = it },
                        label = { Text("شماره تماس") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone
                        ),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        account,
                        { account = it },
                        label = { Text("شماره حساب") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        card,
                        { card = it },
                        label = { Text("شماره کارت") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        skills,
                        { skills = it },
                        label = { Text("مهارت‌ها") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        wage,
                        { wage = it },
                        label = { Text("دستمزد روزانه (تومان)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        )
                    )
                }

                item {
                    OutlinedTextField(
                        overtime,
                        { overtime = it },
                        label = { Text("نرخ پیش‌فرض اضافه‌کاری ساعتی") },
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
                            firstName = first.trim(),
                            lastName = last.trim(),
                            phone = phone,
                            accountNumber = account,
                            cardNumber = card,
                            skills = skills,
                            dailyWage = wage.toLongOrNull() ?: 0,
                            defaultOvertimeHourlyRate =
                                overtime.toLongOrNull() ?: 0
                        )
                    )
                }
            ) {
                Text("ذخیره")
            }
        },

        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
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

    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text(
                "${worker.firstName} ${worker.lastName}",
                fontWeight = FontWeight.Bold
            )
        },

        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("شماره تماس: ${worker.phone}")
                Text("شماره حساب: ${worker.accountNumber}")
                Text("شماره کارت: ${worker.cardNumber}")
                Text("مهارت‌ها: ${worker.skills}")

                HorizontalDivider()

                Text(
                    "خلاصه مالی",
                    color = Purple,
                    fontWeight = FontWeight.Bold
                )

                Text("مجموع دستمزد: ${money(earned)} تومان")
                Text("مجموع پرداخت‌ها: ${money(paid)} تومان")

                Text(
                    "مانده حساب: ${money(earned - paid)} تومان",
                    color = Green,
                    fontWeight = FontWeight.Bold
                )

                HorizontalDivider()

                Text(
                    "نرخ اضافه‌کاری پیش‌فرض: " +
                        "${money(worker.defaultOvertimeHourlyRate)} تومان/ساعت"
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
