package com.allever.daymatter.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

/**
 * 统一数据访问入口，屏蔽 DAO 细节，供 ViewModel 调用。
 */
class Repository private constructor(context: Context) {
    private val db = AppDatabase.get(context)
    private val matterDao = db.matterDao()
    private val sortDao = db.sortDao()

    val prefs = Prefs(context.applicationContext)

    fun observeMatters(sortId: Int): Flow<List<Matter>> =
        if (sortId == ALL_SORT) matterDao.observeAll() else matterDao.observeBySort(sortId)

    fun observeAllMatters(): Flow<List<Matter>> = matterDao.observeReminded()

    fun observeSorts(): Flow<List<Sort>> = sortDao.observeAll()

    suspend fun getSortsOnce(): List<Sort> = sortDao.getAll()

    suspend fun getMatter(id: Int) = matterDao.getById(id)
    suspend fun getAllMattersOnce() = matterDao.getAllOnce()
    fun getAllMattersSync() = matterDao.getAllSync()
    suspend fun addMatter(matter: Matter) = matterDao.insert(matter)
    suspend fun updateMatter(matter: Matter) = matterDao.update(matter)
    suspend fun deleteMatter(matter: Matter) = matterDao.delete(matter)

    suspend fun addSort(name: String): Long {
        val order = sortDao.getAll().maxOfOrNull { it.orderIndex }?.plus(1) ?: 0
        return sortDao.insert(Sort(name = name.trim(), orderIndex = order))
    }

    suspend fun renameSort(sort: Sort, name: String) {
        if (!sort.isDefault) sortDao.update(sort.copy(name = name.trim()))
    }

    suspend fun deleteSort(sort: Sort): Boolean {
        if (sort.isDefault) return false
        if (sortDao.countMattersInSort(sort.id) > 0) return false
        sortDao.delete(sort)
        return true
    }

    companion object {
        const val ALL_SORT = -1

        @Volatile
        private var INSTANCE: Repository? = null

        fun get(context: Context): Repository = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Repository(context).also { INSTANCE = it }
        }
    }
}
