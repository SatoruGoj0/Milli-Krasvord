package az.sozxana.app.data

import android.content.Context
import az.sozxana.app.domain.model.CategoryItem
import az.sozxana.app.domain.model.CrosswordPuzzle
import az.sozxana.app.domain.model.QuestionItem
import kotlinx.serialization.json.Json

object AssetLoader {
    private val json = Json { ignoreUnknownKeys = true }

    fun loadPuzzles(context: Context): List<CrosswordPuzzle> =
        runCatching {
            val raw = context.assets.open("puzzles.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<CrosswordPuzzle>>(raw)
        }.getOrDefault(emptyList())

    fun loadQuestions(context: Context): List<QuestionItem> =
        runCatching {
            val raw = context.assets.open("questions.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<QuestionItem>>(raw)
        }.getOrDefault(emptyList())

    fun loadCategories(context: Context): List<CategoryItem> =
        runCatching {
            val raw = context.assets.open("categories.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<CategoryItem>>(raw)
        }.getOrDefault(emptyList())
}
