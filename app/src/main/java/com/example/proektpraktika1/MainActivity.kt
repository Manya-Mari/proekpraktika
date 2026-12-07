package com.example.proektpraktika1

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.compose.SubcomposeAsyncImage
import com.example.proektpraktika1.data.AppDatabase
import com.example.proektpraktika1.data.RequestCategories
import com.example.proektpraktika1.data.RequestDraft
import com.example.proektpraktika1.data.RequestEntity
import com.example.proektpraktika1.data.RequestPriorities
import com.example.proektpraktika1.data.RequestStatuses
import com.example.proektpraktika1.data.RequestRepository
import com.example.proektpraktika1.data.SettingsRepository
import com.example.proektpraktika1.ui.theme.Proektpraktika1Theme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = AppDatabase.getInstance(applicationContext)
        val factory = RequestViewModel.Factory(
            RequestRepository(database.requestDao()),
            SettingsRepository(applicationContext)
        )
        val viewModel = ViewModelProvider(this, factory)[RequestViewModel::class.java]
        setContent {
            Proektpraktika1Theme {
                RequestJournalApp(viewModel)
            }
        }
    }
}

@Composable
fun RequestJournalApp(viewModel: RequestViewModel) {
    val navController = rememberNavController()
    val requests by viewModel.requests.collectAsState()
    NavHost(navController = navController, startDestination = "list") {
        composable("list") {
            RequestsListScreen(
                viewModel = viewModel,
                onOpen = { navController.navigate("detail/$it") },
                onCreate = { navController.navigate("form") }
            )
        }
        composable("detail/{id}") { entry ->
            val id = entry.arguments?.getString("id")?.toLongOrNull()
            val request = requests.firstOrNull { it.id == id }
            RequestDetailScreen(
                request = request,
                onBack = { navController.popBackStack() },
                onEdit = { if (id != null) navController.navigate("form/$id") },
                onAdvance = { if (id != null) viewModel.advanceStatus(id) },
                onDelete = {
                    if (id != null) viewModel.deleteDraft(id) { navController.popBackStack() }
                }
            )
        }
        composable("form") {
            RequestFormScreen(
                request = null,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }
        composable("form/{id}") { entry ->
            val id = entry.arguments?.getString("id")?.toLongOrNull()
            val request = requests.firstOrNull { it.id == id }
            RequestFormScreen(
                request = request,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RequestsListScreen(
    viewModel: RequestViewModel,
    onOpen: (Long) -> Unit,
    onCreate: () -> Unit
) {
    val requests by viewModel.requests.collectAsState()
    val hideCompleted by viewModel.hideCompleted.collectAsState()
    val loadError by viewModel.loadError.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Все категории") }
    var priority by rememberSaveable { mutableStateOf("Любой приоритет") }
    var status by rememberSaveable { mutableStateOf("Все статусы") }

    val visible = requests.filter { request ->
        val matchesQuery = request.title.contains(query, true) || request.room.contains(query, true)
        val matchesCategory = category == "Все категории" || request.category == category
        val matchesPriority = priority == "Любой приоритет" || request.priority == priority
        val matchesStatus = status == "Все статусы" || request.status == status
        val completedVisible = !hideCompleted || request.status != RequestStatuses.COMPLETED
        matchesQuery && matchesCategory && matchesPriority && matchesStatus && completedVisible
    }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Column {
                    Text("Журнал заявок", fontWeight = FontWeight.Bold)
                    Text("Обслуживание оборудования", style = MaterialTheme.typography.labelSmall)
                }
            })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreate) { Text("+", style = MaterialTheme.typography.headlineMedium) }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Поиск по названию или кабинету") },
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterDropdown("Категория", category, listOf("Все категории") + RequestCategories.all) { category = it }
                FilterDropdown("Приоритет", priority, listOf("Любой приоритет") + RequestPriorities.all) { priority = it }
            }
            FilterDropdown("Статус", status, listOf("Все статусы") + RequestStatuses.all) { status = it }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Скрывать выполненные", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = hideCompleted, onCheckedChange = viewModel::setHideCompleted)
            }
            HorizontalDivider()
            if (loadError != null) {
                Text(loadError!!, color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = viewModel::retryLoad) { Text("Повторить загрузку") }
            }
            when {
                loadError != null -> EmptyState("Ошибка загрузки", "Проверьте сохранённые данные и повторите попытку.")
                requests.isEmpty() -> EmptyState(
                    title = "Заявок пока нет",
                    message = "Нажмите «+», чтобы зарегистрировать первую неисправность."
                )
                visible.isEmpty() -> EmptyState(
                    title = "Ничего не найдено",
                    message = "Измените поисковый запрос или параметры фильтра."
                )
                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(visible, key = { it.id }) { request ->
                        RequestListCard(request = request, onClick = { onOpen(request.id) })
                    }
                    item { Spacer(Modifier.height(76.dp)) }
                }
            }
        }
    }
}

@Composable
private fun FilterDropdown(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text(if (selected.startsWith("Все") || selected.startsWith("Любой")) label else selected)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = { onSelect(option); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun RequestListCard(request: RequestEntity, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(request.title.ifBlank { "Без названия" }, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Text(request.status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Text("Кабинет: ${request.room.ifBlank { "не указан" }}", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(request.category, style = MaterialTheme.typography.labelMedium)
                Text("•")
                Text("Приоритет: ${request.priority.lowercase()}", style = MaterialTheme.typography.labelMedium)
            }
            Text("Создана: ${formatDate(request.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RequestDetailScreen(
    request: RequestEntity?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onAdvance: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Карточка заявки") },
            navigationIcon = { TextButton(onClick = onBack) { Text("Назад") } }
        )
    }) { padding ->
        if (request == null) {
            EmptyState("Заявка не найдена", "Возможно, она была удалена.")
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(request.title.ifBlank { "Черновик без названия" }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Статус: ${request.status}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                DetailLine("Кабинет", request.room.ifBlank { "Не указан" })
                DetailLine("Категория", request.category)
                DetailLine("Приоритет", request.priority)
                DetailLine("Дата создания", formatDate(request.createdAt))
                HorizontalDivider()
                Text("Описание", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(request.description.ifBlank { "Описание не заполнено." })
                if (!request.imageUri.isNullOrBlank()) {
                    Text("Фотография", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    RequestPhoto(request.imageUri, Modifier.fillMaxWidth().height(220.dp))
                } else {
                    Text("Фотография не приложена", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (request.status == RequestStatuses.DRAFT) {
                    Button(onClick = onEdit, modifier = Modifier.fillMaxWidth()) { Text("Редактировать черновик") }
                    OutlinedButton(onClick = { showDeleteDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("Удалить черновик") }
                } else if (request.status == RequestStatuses.NEW || request.status == RequestStatuses.IN_PROGRESS) {
                    Button(onClick = onAdvance, modifier = Modifier.fillMaxWidth()) {
                        Text(if (request.status == RequestStatuses.NEW) "Взять в работу" else "Отметить выполненной")
                    }
                }
            }
        }
    }
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Удалить черновик?") },
            text = { Text("Это действие нельзя отменить.") },
            confirmButton = {
                TextButton(onClick = { showDeleteDialog = false; onDelete() }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row {
        Text("$label: ", fontWeight = FontWeight.SemiBold)
        Text(value)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RequestFormScreen(
    request: RequestEntity?,
    viewModel: RequestViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val error by viewModel.formError.collectAsState()
    var title by remember(request?.id) { mutableStateOf(request?.title.orEmpty()) }
    var description by remember(request?.id) { mutableStateOf(request?.description.orEmpty()) }
    var room by remember(request?.id) { mutableStateOf(request?.room.orEmpty()) }
    var category by remember(request?.id) { mutableStateOf(request?.category ?: RequestCategories.COMPUTER) }
    var priority by remember(request?.id) { mutableStateOf(request?.priority ?: RequestPriorities.NORMAL) }
    var imageUri by remember(request?.id) { mutableStateOf(request?.imageUri) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
                // Some document providers do not offer persistable permissions.
            }
            imageUri = uri.toString()
            viewModel.clearFormError()
        }
    }
    val draft = RequestDraft(title, description, category, room, priority, imageUri)

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (request == null) "Новая заявка" else "Редактирование черновика") },
            navigationIcon = { TextButton(onClick = onBack) { Text("Назад") } }
        )
    }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(title, { title = it; viewModel.clearFormError() }, modifier = Modifier.fillMaxWidth(), label = { Text("Название *") }, singleLine = true)
            OutlinedTextField(description, { description = it; viewModel.clearFormError() }, modifier = Modifier.fillMaxWidth(), label = { Text("Описание *") }, minLines = 3)
            OutlinedTextField(room, { room = it; viewModel.clearFormError() }, modifier = Modifier.fillMaxWidth(), label = { Text("Кабинет *") }, singleLine = true)
            Text("Категория *", fontWeight = FontWeight.SemiBold)
            ChoiceDropdown(category, RequestCategories.all) { category = it }
            Text("Приоритет", fontWeight = FontWeight.SemiBold)
            ChoiceDropdown(priority, RequestPriorities.all) { priority = it }
            Text(
                if (priority == RequestPriorities.HIGH) "Для высокого приоритета фотография обязательна." else "Фотография необязательна.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = { imagePicker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (imageUri == null) "Прикрепить фотографию" else "Заменить фотографию")
            }
            if (imageUri != null) {
                RequestPhoto(imageUri!!, Modifier.fillMaxWidth().height(180.dp))
                TextButton(onClick = { imageUri = null }) { Text("Убрать фотографию") }
            }
            if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
            OutlinedButton(
                onClick = { viewModel.saveDraft(request?.id, draft, onSaved) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Сохранить как черновик") }
            Button(
                onClick = { viewModel.submit(request?.id, draft, onSaved) },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (request == null) "Создать заявку" else "Сохранить заявку") }
            Text("* Обязательные поля для отправки заявки", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ChoiceDropdown(selected: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(selected, modifier = Modifier.weight(1f))
            Text("⌄")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(option) }, onClick = { onSelect(option); expanded = false })
            }
        }
    }
}


@Composable
private fun RequestPhoto(uri: String, modifier: Modifier = Modifier) {
    SubcomposeAsyncImage(
        model = Uri.parse(uri),
        contentDescription = "Фотография неисправности",
        modifier = modifier,
        loading = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Загрузка фотографии…") } },
        error = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Не удалось открыть файл изображения", color = MaterialTheme.colorScheme.error) } }
    )
}

@Composable
private fun EmptyState(title: String, message: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun formatDate(timestamp: Long): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
