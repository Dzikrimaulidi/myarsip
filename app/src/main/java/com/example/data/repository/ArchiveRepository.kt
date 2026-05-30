package com.example.data.repository

import com.example.data.db.UserDao
import com.example.data.db.CategoryDao
import com.example.data.db.DocumentDao
import com.example.data.model.User
import com.example.data.model.Category
import com.example.data.model.Document
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ArchiveRepository(
    private val userDao: UserDao,
    private val categoryDao: CategoryDao,
    private val documentDao: DocumentDao
) {
    val allUsers: Flow<List<User>> = userDao.getAllUsers()
    val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()
    val allDocuments: Flow<List<Document>> = documentDao.getAllDocuments()

    fun getDocumentsByUser(userId: Int): Flow<List<Document>> =
        documentDao.getDocumentsByUser(userId)

    suspend fun insertUser(user: User): Long = userDao.insertUser(user)
    suspend fun updateUser(user: User) = userDao.updateUser(user)
    suspend fun deleteUser(user: User) = userDao.deleteUser(user)
    suspend fun getUserById(id: Int): User? = userDao.getUserById(id)

    suspend fun insertCategory(category: Category): Long = categoryDao.insertCategory(category)
    suspend fun updateCategory(category: Category) = categoryDao.updateCategory(category)
    suspend fun deleteCategory(category: Category) = categoryDao.deleteCategory(category)

    suspend fun insertDocument(document: Document): Long = documentDao.insertDocument(document)
    suspend fun updateDocument(document: Document) = documentDao.updateDocument(document)
    suspend fun deleteDocument(document: Document) = documentDao.deleteDocument(document)

    suspend fun prepopulateDefaultDataIfNeeded() {
        val users = allUsers.first()
        if (users.isEmpty()) {
            val adminId = userDao.insertUser(
                User(
                    username = "admin",
                    fullName = "Administrator Arsip",
                    role = "Admin"
                )
            )
            val userId = userDao.insertUser(
                User(
                    username = "user",
                    fullName = "Staff Arsip",
                    role = "User"
                )
            )

            val cat1 = categoryDao.insertCategory(
                Category(
                    name = "Keuangan",
                    description = "Laporan pajak, SPJ, kuitansi, dan nota keuangan"
                )
            )
            val cat2 = categoryDao.insertCategory(
                Category(
                    name = "Kepegawaian",
                    description = "SK pegawai, absensi, berkas rekrutmen, dan data CV"
                )
            )
            val cat3 = categoryDao.insertCategory(
                Category(
                    name = "Surat Masuk",
                    description = "Arsip surat eksternal yang masuk ke instansi"
                )
            )
            val cat4 = categoryDao.insertCategory(
                Category(
                    name = "Surat Keluar",
                    description = "Arsip surat dinas keluar dan undangan resmi"
                )
            )
            val cat5 = categoryDao.insertCategory(
                Category(
                    name = "Arsip Umum",
                    description = "Berkas pendukung, dokumentasi kegiatan, dan lainnya"
                )
            )

            // Pre-populate some realistic initial files
            documentDao.insertDocument(
                Document(
                    title = "Laporan Keuangan Kuartal I",
                    description = "Laporan realisasi anggaran periode Januari s.d Maret tahun berjalan.",
                    categoryId = cat1.toInt(),
                    uploadedById = adminId.toInt(),
                    fileType = "pdf",
                    fileName = "Laporan_Keuangan_Q1.pdf",
                    filePath = "",
                    fileSize = "2.4 MB"
                )
            )
            documentDao.insertDocument(
                Document(
                    title = "SK Pengangkatan Staff",
                    description = "Surat Keputusan pengangkatan pegawai tetap divisi operasional.",
                    categoryId = cat2.toInt(),
                    uploadedById = userId.toInt(),
                    fileType = "pdf",
                    fileName = "SK_Pengangkatan_Staff_Operational.pdf",
                    filePath = "",
                    fileSize = "1.1 MB"
                )
            )
        }
    }
}
