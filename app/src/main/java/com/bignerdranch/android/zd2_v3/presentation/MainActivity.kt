package com.bignerdranch.android.zd2_v3.presentation

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.ListView
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bignerdranch.android.zd2_v3.data.WeatherApi
import com.bignerdranch.android.zd2_v3.data.AppDatabase
import com.bignerdranch.android.zd2_v3.data.HealthRecord
import com.bignerdranch.android.zd2_v3.data.UserStore
import com.bignerdranch.android.zd2_v3.presentation.theme.AppTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = AppDatabase.get(this)
        val userStore = UserStore(this)
        setContent { AppTheme { App(db, userStore) } }
    }
}

private enum class Screen { LOGIN, HOME, ADD, HISTORY }

@Composable
private fun App(db: AppDatabase, userStore: UserStore) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val records by db.healthDao().getAll().collectAsState(initial = emptyList())
    var screen by rememberSaveable { mutableStateOf(if (userStore.getName() == null) Screen.LOGIN else Screen.HOME) }
    var userName by rememberSaveable { mutableStateOf(userStore.getName() ?: "") }

    when (screen) {
        Screen.LOGIN -> LoginScreen { name ->
            userStore.saveName(name)
            userName = name
            screen = Screen.HOME
        }
        Screen.HOME -> HomeScreen(
            name = userName,
            latest = records.firstOrNull(),
            onAdd = { screen = Screen.ADD },
            onHistory = { screen = Screen.HISTORY }
        )
        Screen.ADD -> AddScreen(
            onBack = { screen = Screen.HOME },
            onSave = { rec ->
                scope.launch {
                    db.healthDao().insert(rec)
                    Toast.makeText(ctx, "Сохранено", Toast.LENGTH_SHORT).show()
                    screen = Screen.HOME
                }
            }
        )
        Screen.HISTORY -> HistoryScreen(
            records = records,
            onBack = { screen = Screen.HOME },
            onDelete = { rec -> scope.launch { db.healthDao().delete(rec) } }
        )
    }
}

@Composable
private fun LoginScreen(onLogin: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Вход", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(name, { name = it }, label = { Text("Имя") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(pass, { pass = it }, label = { Text("Пароль") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        if (error.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (name.isBlank() || pass.isBlank()) error = "Заполните имя и пароль"
                else onLogin(name.trim())
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Войти") }
        Spacer(Modifier.height(8.dp))
        Text("Имя сохраняется в SharedPreferences", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun HomeScreen(
    name: String,
    latest: HealthRecord?,
    onAdd: () -> Unit,
    onHistory: () -> Unit
) {
    var airText by rememberSaveable { mutableStateOf("Нажмите кнопку для загрузки") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState())) {
        Text("Привет, $name", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Последняя запись", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (latest == null) Text("Записей пока нет")
                else Text("Пульс: ${latest.pulse}\nШаги: ${latest.steps}\nСон: ${latest.sleep}\nСамочувствие: ${latest.mood}\nДата: ${latest.date}")
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(onAdd, Modifier.fillMaxWidth()) { Text("Добавить запись") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onHistory, Modifier.fillMaxWidth()) { Text("История") }
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("УФ и температура (API)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(airText)
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    loading = true
                    airText = "Загрузка..."
                    scope.launch {
                        airText = try { WeatherApi.fetch() } catch (e: Exception) { "Ошибка загрузки" }
                        loading = false
                    }
                }, enabled = !loading) { Text("Обновить") }
            }
        }
    }
}

@Composable
private fun AddScreen(onBack: () -> Unit, onSave: (HealthRecord) -> Unit) {
    var pulse by rememberSaveable { mutableStateOf("") }
    var steps by rememberSaveable { mutableStateOf("") }
    var sleep by rememberSaveable { mutableStateOf("") }
    var mood by rememberSaveable { mutableStateOf("Нормально") }
    var error by remember { mutableStateOf("") }
    val moods = listOf("Отлично", "Хорошо", "Нормально", "Плохо")

    Column(Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState())) {
        Text("Новая запись", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(pulse, { pulse = it.filter(Char::isDigit) }, label = { Text("Пульс") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(steps, { steps = it.filter(Char::isDigit) }, label = { Text("Шаги") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(sleep, { sleep = it }, label = { Text("Сон (часы)") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Text("Самочувствие:")
        Spacer(Modifier.height(4.dp))
        moods.forEach { m ->
            Row(Modifier.fillMaxWidth()) {
                RadioButton(selected = mood == m, onClick = { mood = m })
                Text(m, modifier = Modifier.padding(top = 12.dp))
            }
        }
        if (error.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Text(error, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(16.dp))
        Button(onClick = {
            val p = pulse.toIntOrNull()
            val s = steps.toIntOrNull()
            if (p == null || s == null || sleep.isBlank()) error = "Заполните поля корректно"
            else {
                val date = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
                onSave(HealthRecord(pulse = p, steps = s, sleep = sleep.trim(), mood = mood, date = date))
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Сохранить") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onBack, Modifier.fillMaxWidth()) { Text("Назад") }
    }
}

@Composable
private fun HistoryScreen(records: List<HealthRecord>, onBack: () -> Unit, onDelete: (HealthRecord) -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Text("История", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        if (records.isEmpty()) {
            Text("Записей нет")
        } else {
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { ctx ->
                    ListView(ctx).apply {
                        adapter = RecordAdapter(ctx, records, onDelete)
                    }
                },
                update = { listView ->
                    (listView.adapter as RecordAdapter).update(records)
                }
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onBack, Modifier.fillMaxWidth()) { Text("Назад") }
    }
}

private class RecordAdapter(
    private val context: android.content.Context,
    private var items: List<HealthRecord>,
    private val onDelete: (HealthRecord) -> Unit
) : android.widget.BaseAdapter() {

    fun update(newItems: List<HealthRecord>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun getCount(): Int = items.size
    override fun getItem(position: Int): Any = items[position]
    override fun getItemId(position: Int): Long = items[position].id.toLong()

    override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup?): android.view.View {
        val view = convertView ?: android.view.LayoutInflater.from(context)
            .inflate(com.bignerdranch.android.zd2_v3.R.layout.item_record, parent, false)
        val rec = items[position]
        view.findViewById<android.widget.TextView>(com.bignerdranch.android.zd2_v3.R.id.tvDate).text = rec.date
        view.findViewById<android.widget.TextView>(com.bignerdranch.android.zd2_v3.R.id.tvInfo).text =
            "Пульс: ${rec.pulse}, Шаги: ${rec.steps}\nСон: ${rec.sleep}, Самочувствие: ${rec.mood}"
        view.findViewById<android.widget.Button>(com.bignerdranch.android.zd2_v3.R.id.btnDelete).setOnClickListener {
            onDelete(rec)
        }
        return view
    }
}
