package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String,
    val fullName: String,
    val role: String, // "Admin" or "User"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String
)

@Entity(tableName = "documents")
data class Document(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val categoryId: Int, // Refers to Category.id
    val uploadedById: Int, // Refers to User.id
    val uploadDate: Long = System.currentTimeMillis(),
    val fileType: String, // "pdf", "image", "doc", "other", etc.
    val fileName: String,
    val filePath: String, // Path in app's internal files
    val fileSize: String // Formatted string, e.g., "1.2 MB"
)
