package com.example.proektpraktika1

import com.example.proektpraktika1.data.RequestCategories
import com.example.proektpraktika1.data.RequestDraft
import com.example.proektpraktika1.data.RequestPriorities
import com.example.proektpraktika1.data.RequestRules
import com.example.proektpraktika1.data.RequestStatuses
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RequestRulesTest {
    private fun validDraft(priority: String = RequestPriorities.NORMAL, imageUri: String? = null) =
        RequestDraft("Не работает проектор", "Нет изображения при включении", RequestCategories.PROJECTOR, "214", priority, imageUri)

    @Test fun validNormalRequestDoesNotHaveValidationError() {
        assertNull(RequestRules.validationError(validDraft()))
    }

    @Test fun highPriorityRequiresPhoto() {
        assertEquals("Для высокого приоритета необходимо приложить фотографию",
            RequestRules.validationError(validDraft(RequestPriorities.HIGH)))
    }

    @Test fun highPriorityWithPhotoIsValid() {
        assertNull(RequestRules.validationError(validDraft(RequestPriorities.HIGH, "content://photo/1")))
    }

    @Test fun titleIsRequired() {
        assertEquals("Укажите название заявки", RequestRules.validationError(validDraft().copy(title = " ")))
    }

    @Test fun descriptionIsRequired() {
        assertEquals("Добавьте описание неисправности", RequestRules.validationError(validDraft().copy(description = "")))
    }

    @Test fun roomIsRequired() {
        assertEquals("Укажите кабинет", RequestRules.validationError(validDraft().copy(room = "")))
    }

    @Test fun statusMovesFromNewToInProgressAndCompleted() {
        assertEquals(RequestStatuses.IN_PROGRESS, RequestRules.nextStatus(RequestStatuses.NEW))
        assertEquals(RequestStatuses.COMPLETED, RequestRules.nextStatus(RequestStatuses.IN_PROGRESS))
        assertNull(RequestRules.nextStatus(RequestStatuses.COMPLETED))
        assertNull(RequestRules.nextStatus(RequestStatuses.DRAFT))
    }
}
