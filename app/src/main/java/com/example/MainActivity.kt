package com.example

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.Category
import com.example.data.model.Document
import com.example.data.model.User
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ArchiveViewModel
import com.example.utils.ArchiveUtils
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    MainScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: ArchiveViewModel = viewModel()
) {
    val context = LocalContext.current
    
    // Collect Room database flows
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    val filteredDocs by viewModel.filteredDocuments.collectAsStateWithLifecycle()
    
    // UI Local state indicators
    var selectedTab by remember { mutableIntStateOf(0) }
    var showUserSwitcher by remember { mutableStateOf(false) }
    var showUserCrudDialog by remember { mutableStateOf(false) }
    var showCategoryCrudDialog by remember { mutableStateOf(false) }
    var showDocumentUploadDialog by remember { mutableStateOf(false) }
    var selectedDocumentDetail by remember { mutableStateOf<Document?>(null) }
    
    // Editing references
    var editingUser by remember { mutableStateOf<User?>(null) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var editingDocument by remember { mutableStateOf<Document?>(null) }

    // If User switches, reset tab to Catalog (Tab 0) if switched to non-admin
    LaunchedEffect(currentUser) {
        if (currentUser != null && currentUser?.role != "Admin") {
            selectedTab = 0
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header: App Title & Sesi Aktif
            AppHeaderSection(
                currentUser = currentUser,
                onSwitchUserClick = { showUserSwitcher = true }
            )

            // Dynamic Navigation Tabs
            if (currentUser?.role == "Admin") {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Katalog Arsip", fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.Default.FolderZip, contentDescription = "Arsip") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Master Kategori", fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.Default.Category, contentDescription = "Kategori") }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Master Pengguna", fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.Default.People, contentDescription = "Pengguna") }
                    )
                }
            } else {
                // Non-Admin simple indicator
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Role User",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Mode Staff (Akses CRUD Mandiri diaktifkan). Menu Master dikunci.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Main Content Body based on selection
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (selectedTab) {
                    0 -> CatalogTabScreen(
                        filteredDocuments = filteredDocs,
                        categories = allCategories,
                        users = allUsers,
                        viewModel = viewModel,
                        currentUser = currentUser,
                        onDocumentClick = { doc -> selectedDocumentDetail = doc },
                        onUploadClick = { showDocumentUploadDialog = true }
                    )
                    1 -> if (currentUser?.role == "Admin") {
                        CategoryTabScreen(
                            categories = allCategories,
                            onAddCategory = {
                                editingCategory = null
                                showCategoryCrudDialog = true
                            },
                            onEditCategory = { cat ->
                                editingCategory = cat
                                showCategoryCrudDialog = true
                            },
                            onDeleteCategory = { cat ->
                                viewModel.deleteCategory(cat) {
                                    Toast.makeText(context, "Kategori '${cat.name}' dihapus", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                    2 -> if (currentUser?.role == "Admin") {
                        UserTabScreen(
                            users = allUsers,
                            currentUser = currentUser,
                            onAddUser = {
                                editingUser = null
                                showUserCrudDialog = true
                            },
                            onEditUser = { usr ->
                                editingUser = usr
                                showUserCrudDialog = true
                            },
                            onDeleteUser = { usr ->
                                if (usr.id == currentUser?.id) {
                                    Toast.makeText(context, "Tidak bisa menghapus akun sendiri!", Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.deleteUser(usr) {
                                        Toast.makeText(context, "User '${usr.fullName}' dihapus", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        // ================= DIALOGS & SHEET CONTROLS =================

        // 1. User selector dialog
        if (showUserSwitcher) {
            UserSessionSwitcherDialog(
                users = allUsers,
                currentUser = currentUser,
                onDismiss = { showUserSwitcher = false },
                onSelectUser = { usr ->
                    viewModel.selectUser(usr)
                    showUserSwitcher = false
                    Toast.makeText(context, "Masuk sebagai: ${usr.fullName}", Toast.LENGTH_SHORT).show()
                },
                onAddNewUserQuick = {
                    editingUser = null
                    showUserCrudDialog = true
                }
            )
        }

        // 2. User CRUD Dialog
        if (showUserCrudDialog) {
            UserCrudDialog(
                editingUser = editingUser,
                onDismiss = { showUserCrudDialog = false },
                onSave = { username, fullName, role ->
                    if (editingUser == null) {
                        viewModel.createUser(username, fullName, role) {
                            Toast.makeText(context, "User baru tersimpan", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        viewModel.updateUser(editingUser!!.copy(username = username, fullName = fullName, role = role)) {
                            Toast.makeText(context, "Data user diperbarui", Toast.LENGTH_SHORT).show()
                        }
                    }
                    showUserCrudDialog = false
                }
            )
        }

        // 3. Category CRUD Dialog
        if (showCategoryCrudDialog) {
            CategoryCrudDialog(
                editingCategory = editingCategory,
                onDismiss = { showCategoryCrudDialog = false },
                onSave = { name, description ->
                    if (editingCategory == null) {
                        viewModel.createCategory(name, description) {
                            Toast.makeText(context, "Kategori baru ditambahkan", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        viewModel.updateCategory(editingCategory!!.copy(name = name, description = description)) {
                            Toast.makeText(context, "Kategori diperbarui", Toast.LENGTH_SHORT).show()
                        }
                    }
                    showCategoryCrudDialog = false
                }
            )
        }

        // 4. Document upload/edit dialog
        if (showDocumentUploadDialog) {
            DocumentUploadDialog(
                categories = allCategories,
                editingDocument = editingDocument,
                onDismiss = {
                    showDocumentUploadDialog = false
                    editingDocument = null
                },
                onSave = { title, description, catId, fileName, filePath, fileSize, fileType ->
                    if (editingDocument == null) {
                        viewModel.createDocument(
                            title = title,
                            description = description,
                            categoryId = catId,
                            fileName = fileName,
                            filePath = filePath,
                            fileSize = fileSize,
                            fileType = fileType
                        ) {
                            Toast.makeText(context, "Arsip dokumen berhasil diunggah", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        viewModel.updateDocument(
                            editingDocument!!.copy(
                                title = title,
                                description = description,
                                categoryId = catId,
                                fileName = if (filePath.isNotEmpty()) fileName else editingDocument!!.fileName,
                                filePath = if (filePath.isNotEmpty()) filePath else editingDocument!!.filePath,
                                fileSize = if (filePath.isNotEmpty()) fileSize else editingDocument!!.fileSize,
                                fileType = if (filePath.isNotEmpty()) fileType else editingDocument!!.fileType
                            )
                        ) {
                            Toast.makeText(context, "Arsip dokumen diperbarui", Toast.LENGTH_SHORT).show()
                        }
                    }
                    showDocumentUploadDialog = false
                    editingDocument = null
                }
            )
        }

        // 5. Document detail drawer
        selectedDocumentDetail?.let { doc ->
            DocumentDetailDialog(
                document = doc,
                categories = allCategories,
                users = allUsers,
                currentUser = currentUser,
                onDismiss = { selectedDocumentDetail = null },
                onEdit = {
                    editingDocument = doc
                    selectedDocumentDetail = null
                    showDocumentUploadDialog = true
                },
                onDelete = {
                    viewModel.deleteDocument(doc) {
                        Toast.makeText(context, "Dokumen '${doc.title}' dihapus", Toast.LENGTH_SHORT).show()
                        selectedDocumentDetail = null
                    }
                }
            )
        }
    }
}

// ================= COMPOSABLE SECTIONS & SUB-SCREENS =================

@Composable
fun AppHeaderSection(
    currentUser: User?,
    onSwitchUserClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        val uNameInitials = currentUser?.fullName?.split(" ")?.joinToString("") { it.take(1) }?.take(2)?.uppercase() ?: "U"
        
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MyArsip",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Selamat datang, ${currentUser?.fullName ?: "Tamu"}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF64748B)
                )
            }

            // User Identity circle avatar matching the Bento theme
            Surface(
                color = MaterialTheme.colorScheme.secondary,
                shape = CircleShape,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { onSwitchUserClick() }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = uNameInitials,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun CatalogTabScreen(
    filteredDocuments: List<Document>,
    categories: List<Category>,
    users: List<User>,
    viewModel: ArchiveViewModel,
    currentUser: User?,
    onDocumentClick: (Document) -> Unit,
    onUploadClick: () -> Unit
) {
    val query by viewModel.searchText.collectAsStateWithLifecycle()
    val activeCatId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val activeDateFilter by viewModel.selectedDateFilter.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            // 1. Search block with modern bento styling (fully matching search input of the HTML)
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { viewModel.searchText.value = it },
                    placeholder = { Text("Cari arsip atau kategori...", color = Color(0xFF94A3B8)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Cari", tint = Color(0xFF94A3B8)) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.searchText.value = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Bersihkan", tint = Color(0xFF94A3B8))
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.9f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.8f),
                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = Color(0xFF0F172A),
                        unfocusedTextColor = Color(0xFF0F172A)
                    ),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                        .testTag("search_field")
                )
            }

            // 2. Bento Grid Layout
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Card A: Total Arsip (primary styled container)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFFDBEAFE))
                            .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(24.dp))
                            .clickable { viewModel.selectedCategoryId.value = null }
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderZip,
                                    contentDescription = null,
                                    tint = Color(0xFF2563EB),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = String.format("%,d", filteredDocuments.size),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF1E40AF),
                                    lineHeight = 28.sp
                                )
                                Text(
                                    text = "TOTAL ARSIP",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF1E40AF).copy(alpha = 0.6f),
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }

                    // Card B: Data User or Categories Count
                    val countToShow = if (currentUser?.role == "Admin") users.size else categories.size
                    val labelToShow = if (currentUser?.role == "Admin") "DATA USER" else "KATEGORI"
                    val iconToShow = if (currentUser?.role == "Admin") Icons.Default.People else Icons.Default.Category
                    
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(24.dp))
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFEFF6FF))
                            ) {
                                Icon(
                                    imageVector = iconToShow,
                                    contentDescription = null,
                                    tint = Color(0xFF3B82F6),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "$countToShow",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF1E293B),
                                    lineHeight = 28.sp
                                )
                                Text(
                                    text = labelToShow,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF94A3B8),
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                }
            }

            // 3. Bento Block Action: Upload Dokumen Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF1E3A8A))
                        .clickable { onUploadClick() }
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.2f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Upload Dokumen",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "PDF, DOCX, XLS (Maks. 20MB)",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Selanjutnya",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 4. Horizontal filter options list
            item {
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        val selected = activeCatId == null
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectedCategoryId.value = null },
                            label = { Text("Semua Kategori", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = Color(0xFF64748B)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                selected = selected,
                                enabled = true,
                                borderColor = Color(0xFFE2E8F0),
                                selectedBorderColor = Color.Transparent
                            )
                        )
                    }
                    
                    items(categories) { cat ->
                        val selected = activeCatId == cat.id
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectedCategoryId.value = cat.id },
                            label = { Text(cat.name, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = Color(0xFF64748B)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                selected = selected,
                                enabled = true,
                                borderColor = Color(0xFFE2E8F0),
                                selectedBorderColor = Color.Transparent
                            )
                        )
                    }
                }
            }

            // 5. Recent archives header line with selector
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Arsip Terbaru",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF334155),
                        modifier = Modifier.weight(1f)
                    )

                    if (query.isNotEmpty() || activeCatId != null || activeDateFilter != "Semua Waktu") {
                        TextButton(
                            onClick = { viewModel.clearSearchFilters() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterListOff,
                                contentDescription = "Clear",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        val dateFilters = listOf("Semua Waktu", "Hari Ini", "7 Hari Terakhir", "30 Hari Terakhir")
                        var expandedDateMenu by remember { mutableStateOf(false) }

                        Box {
                            TextButton(
                                onClick = { expandedDateMenu = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(activeDateFilter, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                            }

                            DropdownMenu(
                                expanded = expandedDateMenu,
                                onDismissRequest = { expandedDateMenu = false }
                            ) {
                                dateFilters.forEach { label ->
                                    DropdownMenuItem(
                                        text = { Text(label, fontSize = 13.sp) },
                                        onClick = {
                                            viewModel.selectedDateFilter.value = label
                                            expandedDateMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Documents listing list
            if (filteredDocuments.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = "Kosong",
                                tint = Color(0xFF94A3B8).copy(alpha = 0.5f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Tidak Ada Berkas Ditemukan",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color(0xFF64748B)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Silakan sesuaikan filter atau kata kunci pencarian Anda.",
                                fontSize = 11.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            } else {
                items(filteredDocuments) { doc ->
                    val catLabel = categories.find { it.id == doc.categoryId }?.name ?: "Tanpa Kategori"
                    val uploaderLabel = users.find { it.id == doc.uploadedById }?.fullName ?: "Sistem"
                    
                    Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) {
                        DocumentCardItem(
                            document = doc,
                            categoryLabel = catLabel,
                            uploaderLabel = uploaderLabel,
                            onClick = { onDocumentClick(doc) }
                        )
                    }
                }
            }
        }

        // Action FAB to Upload file
        FloatingActionButton(
            onClick = onUploadClick,
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .testTag("upload_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Tambah")
        }
    }
}

@Composable
fun DocumentCardItem(
    document: Document,
    categoryLabel: String,
    uploaderLabel: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag("doc_item_${document.id}"),
        color = Color.White,
        shadowElevation = 0.5.dp,
        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left square type indicator icon with pastel text
            val fileTypeUpper = document.fileType.uppercase()
            val (bgColor, textColor) = when (document.fileType.lowercase()) {
                "pdf" -> Color(0xFFFEF2F2) to Color(0xFFEF4444)
                "jpg", "jpeg", "png" -> Color(0xFFEFF6FF) to Color(0xFF3B82F6)
                "doc", "docx" -> Color(0xFFEEF2FF) to Color(0xFF1E3A8A)
                else -> Color(0xFFF1F5F9) to Color(0xFF64748B)
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
            ) {
                Text(
                    text = fileTypeUpper,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    color = textColor
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = document.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFF0F172A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(modifier = Modifier.height(2.dp))
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = categoryLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF64748B)
                    )
                    Text(
                        text = "•",
                        fontSize = 10.sp,
                        color = Color(0xFFCBD5E1)
                    )
                    Text(
                        text = ArchiveUtils.formatOnlyDate(document.uploadDate),
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            // Context Actions placeholder / visual layout match
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Opsi",
                tint = Color(0xFFCBD5E1),
                modifier = Modifier.padding(4.dp)
            )
        }
    }
}

@Composable
fun CategoryTabScreen(
    categories: List<Category>,
    onAddCategory: () -> Unit,
    onEditCategory: (Category) -> Unit,
    onDeleteCategory: (Category) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pengelolaan Kategori",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Master data untuk penggolongan klasifikasi berkas arsip.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                }

                Button(
                    onClick = onAddCategory,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah")
                }
            }

            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

            if (categories.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Belum ada kategori. Klik tambah untuk membuat kategori master.")
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { cat ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cat_card_${cat.id}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = "Folder Kategori",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cat.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = cat.description,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                                
                                Row {
                                    IconButton(onClick = { onEditCategory(cat) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Kategori", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onDeleteCategory(cat) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hapus Kategori", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserTabScreen(
    users: List<User>,
    currentUser: User?,
    onAddUser: () -> Unit,
    onEditUser: (User) -> Unit,
    onDeleteUser: (User) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Manajemen Pengguna",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Kelola data user dan otorisasi hak akses (Admin / User).",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                }

                Button(
                    onClick = onAddUser,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Tambah")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Daftar")
                }
            }

            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(users) { usr ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("user_card_${usr.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape)
                            ) {
                                Icon(Icons.Default.AccountCircle, contentDescription = "Account", tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = usr.fullName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (usr.id == currentUser?.id) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "Sesi Aktif",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "@${usr.username}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    color = if (usr.role == "Admin") Color(0xFFFEE2E2) else Color(0xFFDBEAFE),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = usr.role,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (usr.role == "Admin") Color(0xFF991B1B) else Color(0xFF1E40AF),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            
                            Row {
                                IconButton(onClick = { onEditUser(usr) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit User", tint = MaterialTheme.colorScheme.primary)
                                }
                                if (usr.id != currentUser?.id) {
                                    IconButton(onClick = { onDeleteUser(usr) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hapus User", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ================= SUB-DIALOGS COMPONENTS =================

@Composable
fun UserSessionSwitcherDialog(
    users: List<User>,
    currentUser: User?,
    onDismiss: () -> Unit,
    onSelectUser: (User) -> Unit,
    onAddNewUserQuick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.SwapCalls, contentDescription = "Log", tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ganti Sesi Pengguna", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Pilih akun di bawah untuk bertukar hak akses (Admin / User) :",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                ) {
                    items(users) { usr ->
                        val active = usr.id == currentUser?.id
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectUser(usr) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), CircleShape)
                                ) {
                                    Text(
                                        text = usr.fullName.take(1).uppercase(),
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(usr.fullName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("@${usr.username}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                }
                                Surface(
                                    color = if (usr.role == "Admin") Color(0xFFFEE2E2) else Color(0xFFDBEAFE),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = usr.role,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (usr.role == "Admin") Color(0xFF991B1B) else Color(0xFF1E40AF),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onAddNewUserQuick()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Add")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Daftar Pengguna Baru")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

@Composable
fun UserCrudDialog(
    editingUser: User?,
    onDismiss: () -> Unit,
    onSave: (username: String, fullName: String, role: String) -> Unit
) {
    var username by remember { mutableStateOf(editingUser?.username ?: "") }
    var fullName by remember { mutableStateOf(editingUser?.fullName ?: "") }
    var role by remember { mutableStateOf(editingUser?.role ?: "User") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = if (editingUser == null) "Daftarkan Pengguna Baru" else "Edit Data Pengguna", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Nama Lengkap") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Pilih Hak Akses (User Role) :", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { role = "User" }
                    ) {
                        RadioButton(selected = role == "User", onClick = { role = "User" })
                        Text("User (Staff)", fontSize = 13.sp)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { role = "Admin" }
                    ) {
                        RadioButton(selected = role == "Admin", onClick = { role = "Admin" })
                        Text("Admin", fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (username.trim().isNotEmpty() && fullName.trim().isNotEmpty()) {
                        onSave(username, fullName, role)
                    }
                },
                enabled = username.trim().isNotEmpty() && fullName.trim().isNotEmpty()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun CategoryCrudDialog(
    editingCategory: Category?,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String) -> Unit
) {
    var name by remember { mutableStateOf(editingCategory?.name ?: "") }
    var description by remember { mutableStateOf(editingCategory?.description ?: "") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = if (editingCategory == null) "Tambah Kategori Master" else "Edit Kategori Master", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Kategori") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi Kategori") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isNotEmpty()) {
                        onSave(name, description)
                    }
                },
                enabled = name.trim().isNotEmpty()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun DocumentUploadDialog(
    categories: List<Category>,
    editingDocument: Document?,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, categoryId: Int, fileName: String, filePath: String, fileSize: String, fileType: String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(editingDocument?.title ?: "") }
    var description by remember { mutableStateOf(editingDocument?.description ?: "") }
    var selectedCatId by remember { mutableStateOf<Int?>(editingDocument?.categoryId ?: categories.firstOrNull()?.id) }
    
    // File upload references
    var selectedFileName by remember { mutableStateOf(editingDocument?.fileName ?: "Belum ada berkas dipilih") }
    var selectedFilePath by remember { mutableStateOf("") }
    var selectedFileSize by remember { mutableStateOf(editingDocument?.fileSize ?: "0 B") }
    var selectedFileType by remember { mutableStateOf(editingDocument?.fileType ?: "pdf") }

    // System File picker capability
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val meta = ArchiveUtils.getFileInfo(context, it)
            val savedPath = ArchiveUtils.copyUriToInternalStorage(context, it, meta.name)
            
            if (savedPath.isNotEmpty()) {
                selectedFileName = meta.name
                selectedFilePath = savedPath
                selectedFileSize = meta.size
                selectedFileType = meta.extension.ifEmpty { "pdf" }
                
                // Set default title auto if empty
                if (title.isEmpty()) {
                    title = meta.name.substringBeforeLast('.')
                }
                Toast.makeText(context, "Berkas dipilih: ${meta.name}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Gagal memproses berkas!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = if (editingDocument == null) "Unggah Arsip Baru" else "Edit Arsip Berkas", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Arsip berkas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi / Catatan") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Category selection dropdown UI representation
                Text("Kategori Arsip :", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                var expandedCatMenu by remember { mutableStateOf(false) }
                val catNameSelected = categories.find { it.id == selectedCatId }?.name ?: "Pilih Kategori"

                Box {
                    Button(
                        onClick = { expandedCatMenu = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(catNameSelected, modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                        }
                    }

                    DropdownMenu(
                        expanded = expandedCatMenu,
                        onDismissRequest = { expandedCatMenu = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    selectedCatId = cat.id
                                    expandedCatMenu = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                // Real file picker attachment area
                Text("Lampiran File Dokumen (PDF, Foto, docx, dsb.) :", fontSize = 11.sp, fontWeight = FontWeight.Bold)

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { filePickerLauncher.launch("*/*") }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = "Pilih File",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedFileName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Ukuran: $selectedFileSize  |  Format: .${selectedFileType.uppercase()}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        
                        IconButton(onClick = { filePickerLauncher.launch("*/*") }) {
                            Icon(
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = "Ambil File",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().isNotEmpty() && selectedCatId != null) {
                        onSave(
                            title,
                            description,
                            selectedCatId!!,
                            selectedFileName,
                            selectedFilePath,
                            selectedFileSize,
                            selectedFileType
                        )
                    }
                },
                enabled = title.trim().isNotEmpty() && selectedCatId != null
            ) {
                Text("Simpan & Unggah")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun DocumentDetailDialog(
    document: Document,
    categories: List<Category>,
    users: List<User>,
    currentUser: User?,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val categoryLabel = categories.find { it.id == document.categoryId }?.name ?: "Tanpa Kategori"
    val uploaderLabel = users.find { it.id == document.uploadedById }?.fullName ?: "Sistem"
    
    // Check access permission to edit or delete: Admin has global access; User can manage their own files
    val hasAccess = currentUser?.role == "Admin" || currentUser?.id == document.uploadedById

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val icon = when (document.fileType.lowercase()) {
                    "pdf" -> Icons.Default.PictureAsPdf
                    "jpg", "jpeg", "png" -> Icons.Default.Image
                    else -> Icons.Default.InsertDriveFile
                }
                Icon(icon, contentDescription = document.fileType, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(document.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Category & Date header line
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = categoryLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = ".${document.fileType.uppercase()}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Catatan / Deskripsi:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
                Text(
                    text = document.description.ifEmpty { "(Tidak ada catatan tambahan)" },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 4.dp))

                // Detail specs list
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Nama File:", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text(document.fileName, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ukuran File:", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text(document.fileSize, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Diunggah Oleh:", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text(uploaderLabel, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tanggal Unggah:", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text(ArchiveUtils.formatTimestamp(document.uploadDate), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                }

                // If document carries a physical path on device internal memory
                if (document.filePath.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Lokasi Lokal Pada Memory:",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                            Text(
                                text = document.filePath,
                                fontSize = 9.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // If user doesn't have access to edit, show a small notice
                if (!hasAccess) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "* Anda tidak memiliki hak akses mengubah arsip ini. Akses dibatasi untuk Pengunggah atau Administrator.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Open File view Simulation
                Button(
                    onClick = {
                        if (document.filePath.isNotEmpty()) {
                            val f = File(document.filePath)
                            if (f.exists()) {
                                Toast.makeText(context, "Membuka ${document.fileName} ...", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Berkas fisik belum diintegrasikan.", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(context, "Format berkas bawaan sistem (Simulasi)", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = "Buka", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Buka / Pratinjau", fontSize = 12.sp)
                }

                if (hasAccess) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}
