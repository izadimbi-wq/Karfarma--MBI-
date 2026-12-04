package com.izadimbi.karfarma

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.izadimbi.karfarma.data.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val dao by lazy { AppDatabase.get(this).dao() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { HomeScreen(dao) } } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(dao: AppDao) {
    val workers by dao.observeWorkers().collectAsStateWithLifecycle(initialValue = emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Worker?>(null) }
    Scaffold(
        topBar = { TopAppBar(title = { Text("کارفرما Mbi") }, actions = {
            TextButton(onClick = { showAdd = true }) { Text("افزودن کارگر") }
        }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("مدیریت کارگران", style = MaterialTheme.typography.titleLarge)
            Text("اطلاعات به‌صورت محلی روی دستگاه ذخیره می‌شود.", style = MaterialTheme.typography.bodySmall)
            if (workers.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("هنوز کارگری ثبت نشده است")
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(workers, key = { it.id }) { worker ->
                        Card(onClick = { selected = worker }, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("${worker.firstName} ${worker.lastName}", style = MaterialTheme.typography.titleMedium)
                                    Text(if (worker.active) "فعال" else "غیرفعال", style = MaterialTheme.typography.bodySmall)
                                    Text("دستمزد روزانه: ${worker.dailyWage} تومان", style = MaterialTheme.typography.bodySmall)
                                }
                                Text("مشاهده")
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd) AddWorkerDialog(onDismiss = { showAdd = false }, onSave = {
        kotlinx.coroutines.MainScope().launch { dao.insertWorker(it) }
        showAdd = false
    })
    selected?.let { worker ->
        WorkerDetailsDialog(worker, dao, onDismiss = { selected = null })
    }
}

@Composable
private fun AddWorkerDialog(onDismiss: () -> Unit, onSave: (Worker) -> Unit) {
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
        title = { Text("ثبت کارگر جدید") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 440.dp)) {
                item { OutlinedTextField(first, { first = it }, label = { Text("نام") }, singleLine = true) }
                item { OutlinedTextField(last, { last = it }, label = { Text("نام خانوادگی") }, singleLine = true) }
                item { OutlinedTextField(phone, { phone = it }, label = { Text("شماره تماس") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)) }
                item { OutlinedTextField(account, { account = it }, label = { Text("شماره حساب") }, singleLine = true) }
                item { OutlinedTextField(card, { card = it }, label = { Text("شماره کارت") }, singleLine = true) }
                item { OutlinedTextField(skills, { skills = it }, label = { Text("مهارت‌ها") }) }
                item { OutlinedTextField(wage, { wage = it }, label = { Text("دستمزد روزانه (تومان)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) }
                item { OutlinedTextField(overtime, { overtime = it }, label = { Text("نرخ پیش‌فرض اضافه‌کاری ساعتی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) }
            }
        },
        confirmButton = {
            TextButton(enabled = first.isNotBlank() && last.isNotBlank(), onClick = {
                onSave(Worker(firstName = first.trim(), lastName = last.trim(), phone = phone, accountNumber = account, cardNumber = card, skills = skills, dailyWage = wage.toLongOrNull() ?: 0, defaultOvertimeHourlyRate = overtime.toLongOrNull() ?: 0))
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun WorkerDetailsDialog(worker: Worker, dao: AppDao, onDismiss: () -> Unit) {
    val earned by dao.observeEarned(worker.id).collectAsStateWithLifecycle(initialValue = 0L)
    val paid by dao.observePaid(worker.id).collectAsStateWithLifecycle(initialValue = 0L)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${worker.firstName} ${worker.lastName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تماس: ${worker.phone}")
                Text("مهارت: ${worker.skills}")
                Text("مجموع دستمزد ثبت‌شده: $earned تومان")
                Text("مجموع پرداخت‌ها: $paid تومان")
                Text("مانده حساب: ${earned - paid} تومان")
                Text("نرخ اضافه‌کاری پیش‌فرض: ${worker.defaultOvertimeHourlyRate} تومان/ساعت")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}
