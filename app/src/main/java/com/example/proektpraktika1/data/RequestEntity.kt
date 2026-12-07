package com.example.proektpraktika1.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object RequestCategories {
    const val COMPUTER = "Компьютер"
    const val NETWORK = "Сеть"
    const val PROJECTOR = "Проектор"
    const val PERIPHERALS = "Периферия"
    const val FURNITURE = "Мебель"
    const val OTHER = "Другое"
    val all = listOf(COMPUTER, NETWORK, PROJECTOR, PERIPHERALS, FURNITURE, OTHER)
}

object RequestPriorities {
    const val NORMAL = "Обычный"
    const val HIGH = "Высокий"
    val all = listOf(NORMAL, HIGH)
}

object RequestStatuses {
    const val DRAFT = "Черновик"
    const val NEW = "Новая"
    const val IN_PROGRESS = "В работе"
    const val COMPLETED = "Выполнена"
    val all = listOf(DRAFT, NEW, IN_PROGRESS, COMPLETED)
}

@Entity(tableName = "requests")
data class RequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val description: String = "",
    val category: String = RequestCategories.COMPUTER,
    val room: String = "",
    val priority: String = RequestPriorities.NORMAL,
    val status: String = RequestStatuses.DRAFT,
    val imageUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class RequestDraft(
    val title: String,
    val description: String,
    val category: String,
    val room: String,
    val priority: String,
    val imageUri: String?
)

object RequestRules {
    fun validationError(draft: RequestDraft): String? = when {
        draft.title.isBlank() -> "Укажите название заявки"
        draft.description.isBlank() -> "Добавьте описание неисправности"
        draft.category !in RequestCategories.all -> "Выберите категорию"
        draft.room.isBlank() -> "Укажите кабинет"
        draft.priority == RequestPriorities.HIGH && draft.imageUri.isNullOrBlank() ->
            "Для высокого приоритета необходимо приложить фотографию"
        else -> null
    }

    fun nextStatus(status: String): String? = when (status) {
        RequestStatuses.NEW -> RequestStatuses.IN_PROGRESS
        RequestStatuses.IN_PROGRESS -> RequestStatuses.COMPLETED
        else -> null
    }
}
