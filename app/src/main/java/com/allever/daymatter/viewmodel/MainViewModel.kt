package com.allever.daymatter.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.allever.daymatter.data.Matter
import com.allever.daymatter.data.Repository
import com.allever.daymatter.data.Sort
import com.allever.daymatter.reminder.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository.get(app)

    val sorts: StateFlow<List<Sort>> = repo.observeSorts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun mattersFlow(sortId: Int) = repo.observeMatters(sortId)

    suspend fun getMatter(id: Int) = repo.getMatter(id)
    suspend fun getSortsOnce() = repo.getSortsOnce()

    /** 所有开启了提醒的事件（供提醒管理页展示） */
    val remindedMatters: StateFlow<List<Matter>> = repo.observeAllMatters()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun turnOffReminder(matter: Matter, onDone: (() -> Unit)? = null) = viewModelScope.launch {
        repo.updateMatter(matter.copy(remindEnabled = false, updatedAt = System.currentTimeMillis()))
        ReminderScheduler.cancel(getApplication(), matter.id)
        onDone?.invoke()
    }

    fun rescheduleAll(onDone: (() -> Unit)? = null) = viewModelScope.launch {
        ReminderScheduler.rescheduleAll(getApplication())
        onDone?.invoke()
    }

    fun addMatter(matter: Matter, onDone: (() -> Unit)? = null) = viewModelScope.launch {
        val id = repo.addMatter(matter).toInt()
        ReminderScheduler.schedule(getApplication(), matter.copy(id = id))
        onDone?.invoke()
    }

    fun updateMatter(matter: Matter, onDone: (() -> Unit)? = null) = viewModelScope.launch {
        repo.updateMatter(matter)
        ReminderScheduler.schedule(getApplication(), matter)
        onDone?.invoke()
    }

    fun deleteMatter(matter: Matter) = viewModelScope.launch {
        repo.deleteMatter(matter)
        ReminderScheduler.cancel(getApplication(), matter.id)
    }

    /** 撤销删除：保留原 id 重新插入，并恢复提醒排程。 */
    fun restoreMatter(matter: Matter) = viewModelScope.launch {
        repo.addMatter(matter)
        ReminderScheduler.schedule(getApplication(), matter)
    }

    fun addSort(name: String, onDone: ((Long) -> Unit)? = null) = viewModelScope.launch {
        onDone?.invoke(repo.addSort(name))
    }

    fun renameSort(sort: Sort, name: String) = viewModelScope.launch { repo.renameSort(sort, name) }

    fun deleteSort(sort: Sort, onResult: ((Boolean) -> Unit)? = null) = viewModelScope.launch {
        onResult?.invoke(repo.deleteSort(sort))
    }
}
