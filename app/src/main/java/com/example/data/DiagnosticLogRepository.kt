package com.example.data

import kotlinx.coroutines.flow.Flow

class DiagnosticLogRepository(private val dao: DiagnosticDao) {
    val sessions: Flow<List<DiagnosticSessionEntity>> = dao.getAllSessions()

    suspend fun saveSession(session: DiagnosticSessionEntity): Long = dao.insertSession(session)

    suspend fun deleteSession(id: Long) = dao.deleteSessionById(id)

    suspend fun clearAll() = dao.clearAllSessions()
}
