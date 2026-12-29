package com.example.data.repository

import com.example.data.local.ScanDao
import com.example.data.model.ScanItem
import kotlinx.coroutines.flow.Flow

class ScanRepository(private val scanDao: ScanDao) {

    val allScans: Flow<List<ScanItem>> = scanDao.getAllScans()
    val allScansOldestFirst: Flow<List<ScanItem>> = scanDao.getAllScansOldestFirst()
    val recentScans: Flow<List<ScanItem>> = scanDao.getRecentScans(limit = 10)

    fun search(query: String): Flow<List<ScanItem>> = scanDao.searchScans(query)

    suspend fun getScanById(id: Long): ScanItem? = scanDao.getScanById(id)

    suspend fun getScanByRawValue(rawValue: String): ScanItem? = scanDao.getScanByRawValue(rawValue)

    suspend fun insert(item: ScanItem): Long = scanDao.insertScan(item)

    suspend fun deleteById(id: Long) = scanDao.deleteScanById(id)

    suspend fun clearHistory() = scanDao.clearAll()
}
