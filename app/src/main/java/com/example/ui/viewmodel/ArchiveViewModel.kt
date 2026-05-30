package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.Category
import com.example.data.model.Document
import com.example.data.model.User
import com.example.data.repository.ArchiveRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

class ArchiveViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ArchiveRepository
    
    // UI reactive states
    val allUsers: StateFlow<List<User>>
    val allCategories: StateFlow<List<Category>>
    val allDocuments: StateFlow<List<Document>>

    // Active session
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    // Search & Filter parameters
    val searchText = MutableStateFlow("")
    val selectedCategoryId = MutableStateFlow<Int?>(null)
    val selectedDateFilter = MutableStateFlow<String>("Semua Waktu") // "Hari Ini", "7 Hari Terakhir", "30 Hari Terakhir", "Semua Waktu"

    // Combined filtered output
    val filteredDocuments: StateFlow<List<Document>>

    init {
        val db = AppDatabase.getDatabase(application)
        repository = ArchiveRepository(db.userDao(), db.categoryDao(), db.documentDao())

        allUsers = repository.allUsers.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allCategories = repository.allCategories.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allDocuments = repository.allDocuments.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Initialize default database seeding on background
        viewModelScope.launch {
            repository.prepopulateDefaultDataIfNeeded()
            // Auto login to default user (Administrator) on launch
            allUsers.first { it.isNotEmpty() }
            val adminUser = allUsers.value.find { it.role == "Admin" } ?: allUsers.value.firstOrNull()
            _currentUser.value = adminUser
        }

        // Live calculation for fast searching & date/category filtering
        filteredDocuments = combine(
            allDocuments,
            searchText,
            selectedCategoryId,
            selectedDateFilter
        ) { docs, query, catId, dateFilter ->
            docs.filter { doc ->
                // 1. Text Query Filter
                val matchesQuery = query.isEmpty() || 
                        doc.title.contains(query, ignoreCase = true) ||
                        doc.description.contains(query, ignoreCase = true) ||
                        doc.fileName.contains(query, ignoreCase = true)

                // 2. Category Filter
                val matchesCategory = catId == null || doc.categoryId == catId

                // 3. Date Range Filter
                val currentTime = System.currentTimeMillis()
                val matchesDate = when (dateFilter) {
                    "Hari Ini" -> {
                        val oneDayMs = 24 * 60 * 60 * 1000L
                        (currentTime - doc.uploadDate) <= oneDayMs
                    }
                    "7 Hari Terakhir" -> {
                        val sevenDaysMs = 7 * 24 * 60 * 60 * 1000L
                        (currentTime - doc.uploadDate) <= sevenDaysMs
                    }
                    "30 Hari Terakhir" -> {
                        val thirtyDaysMs = 30 * 24 * 60 * 60 * 1000L
                        (currentTime - doc.uploadDate) <= thirtyDaysMs
                    }
                    else -> true // "Semua Waktu"
                }

                matchesQuery && matchesCategory && matchesDate
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    // Auth actions
    fun selectUser(user: User) {
        _currentUser.value = user
    }

    // CRUD USER
    fun createUser(username: String, fullName: String, role: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val user = User(username = username.trim(), fullName = fullName.trim(), role = role)
            repository.insertUser(user)
            onComplete()
        }
    }

    fun updateUser(user: User, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateUser(user)
            // Refresh currentUser if updated
            if (_currentUser.value?.id == user.id) {
                _currentUser.value = user
            }
            onComplete()
        }
    }

    fun deleteUser(user: User, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteUser(user)
            // If active user is deleted, switch to another first available
            if (_currentUser.value?.id == user.id) {
                val remUsers = allUsers.value.filter { it.id != user.id }
                _currentUser.value = remUsers.firstOrNull()
            }
            onComplete()
        }
    }

    // CRUD CATEGORY
    fun createCategory(name: String, description: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val category = Category(name = name.trim(), description = description.trim())
            repository.insertCategory(category)
            onComplete()
        }
    }

    fun updateCategory(category: Category, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateCategory(category)
            onComplete()
        }
    }

    fun deleteCategory(category: Category, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            // Reset category filter if deleted
            if (selectedCategoryId.value == category.id) {
                selectedCategoryId.value = null
            }
            onComplete()
        }
    }

    // CRUD DOCUMENT
    fun createDocument(
        title: String,
        description: String,
        categoryId: Int,
        fileName: String,
        filePath: String,
        fileSize: String,
        fileType: String,
        onComplete: () -> Unit = {}
    ) {
        val creatorId = _currentUser.value?.id ?: 0
        viewModelScope.launch {
            val doc = Document(
                title = title.trim(),
                description = description.trim(),
                categoryId = categoryId,
                uploadedById = creatorId,
                fileName = fileName,
                filePath = filePath,
                fileSize = fileSize,
                fileType = fileType,
                uploadDate = System.currentTimeMillis()
            )
            repository.insertDocument(doc)
            onComplete()
        }
    }

    fun updateDocument(doc: Document, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateDocument(doc)
            onComplete()
        }
    }

    fun deleteDocument(doc: Document, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            // Delete actual file from physical storage if stored
            if (doc.filePath.isNotEmpty()) {
                val file = File(doc.filePath)
                if (file.exists()) {
                    file.delete()
                }
            }
            repository.deleteDocument(doc)
            onComplete()
        }
    }

    // Reset filters
    fun clearSearchFilters() {
        searchText.value = ""
        selectedCategoryId.value = null
        selectedDateFilter.value = "Semua Waktu"
    }
}
