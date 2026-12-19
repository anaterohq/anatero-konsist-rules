package com.example.services.board.data.repository

import com.example.services.board.domain.SortBoardUseCase

interface BoardRepository {
    suspend fun load(): Result<List<String>>
}

@Single
class DefaultBoardRepository(private val sort: SortBoardUseCase) : BoardRepository
