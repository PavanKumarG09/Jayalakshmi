package com.example.jayalakshmi.presentation.sarees

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.jayalakshmi.data.Saree
import com.example.jayalakshmi.data.SareeCategory
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.BurgundyDark
import com.example.jayalakshmi.ui.theme.Charcoal
import com.example.jayalakshmi.ui.theme.Ivory
import com.example.jayalakshmi.ui.theme.SoftBeige
import com.example.jayalakshmi.ui.theme.StatusPaid
import com.example.jayalakshmi.ui.theme.StatusPending
import com.example.jayalakshmi.ui.theme.WarmGrey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.lazy.items

private fun sareeRupee(n: Long): String = "₹" + "%,d".format(n)

private val DeleteRed = Color(0xFFB3261E)

@Composable
fun SareesScreen(
    userName: String,
    vm: SareeViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showAdd by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var lastTick by remember { mutableStateOf(state.savedTick) }

    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.messageShown()
        }
    }
    LaunchedEffect(state.savedTick) {
        if (state.savedTick != lastTick) {
            lastTick = state.savedTick
            showAdd = false
            showEdit = false
        }
    }

    val category = state.category
    val opened = state.opened

    BackHandler(enabled = category != null) {
        if (opened != null) vm.closeDetail() else vm.closeCategory()
    }

    when {
        category == null -> TypesScreen(onPick = { vm.openCategory(it) })
        opened != null -> SareeDetail(
            saree = opened,
            deleting = state.saving,
            onBack = { vm.closeDetail() },
            onEdit = { showEdit = true },
            onDelete = { vm.deleteSaree(opened.id) }
        )
        else -> CategoryScreen(
            category = category,
            sarees = state.sarees,
            loading = state.loading,
            error = state.error,
            onBack = { vm.closeCategory() },
            onOpen = { vm.open(it.id) },
            onAdd = { showAdd = true }
        )
    }

    if (showAdd) {
        SareeForm(
            title = "Add saree",
            initial = null,
            saving = state.saving,
            onSave = { name, price, stock, photo ->
                vm.addSaree(name, price, stock, photo, userName)
            },
            onDismiss = { showAdd = false }
        )
    }
    if (showEdit && opened != null) {
        SareeForm(
            title = "Edit saree",
            initial = opened,
            saving = state.saving,
            onSave = { name, price, stock, photo ->
                vm.updateSaree(opened.id, name, price, stock, photo, userName)
            },
            onDismiss = { showEdit = false }
        )
    }
}

// ---------------- Header ----------------

@Composable
private fun SareeHeader(title: String, subtitle: String, onBack: (() -> Unit)?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.verticalGradient(listOf(Burgundy, BurgundyDark)))
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ChevronLeft, "Back", tint = Ivory)
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
            Column {
                Text(
                    title,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = Ivory
                )
                Text(subtitle, fontSize = 13.sp, color = AntiqueGold)
            }
        }
    }
}

// ---------------- 1. Types of Sarees ----------------

@Composable
private fun TypesScreen(onPick: (SareeCategory) -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(Ivory)) {
        SareeHeader("Types of Sarees", "POWER LOOM • SILK & SAREES", null)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(SareeCategory.values().toList()) { c ->
                Surface(
                    onClick = { onPick(c) },
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height(30.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(AntiqueGold)
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(
                            c.label,
                            modifier = Modifier.weight(1f),
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Burgundy
                        )
                        Icon(Icons.Default.ChevronRight, null, tint = WarmGrey)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

// ---------------- 2. Sarees of one type (photo grid) ----------------

@Composable
private fun CategoryScreen(
    category: SareeCategory,
    sarees: List<Saree>,
    loading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onOpen: (Saree) -> Unit,
    onAdd: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(Ivory)) {
        Column(modifier = Modifier.fillMaxSize()) {
            SareeHeader(category.label, "${sarees.size} sarees", onBack)

            when {
                loading -> Box(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator(color = Burgundy) }

                error != null -> Text(
                    "Could not load: $error",
                    modifier = Modifier.padding(16.dp),
                    color = StatusPending,
                    fontSize = 13.sp
                )

                sarees.isEmpty() -> Text(
                    "No sarees added under ${category.label} yet. Tap + to add one.",
                    modifier = Modifier.padding(24.dp),
                    color = WarmGrey,
                    fontSize = 14.sp
                )

                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(sarees, key = { it.id }) { s ->
                        SareeCard(s) { onOpen(s) }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAdd,
            containerColor = Burgundy,
            contentColor = Ivory,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(Icons.Default.Add, "Add saree")
        }
    }
}

@Composable
private fun SareePhoto(photo: String, modifier: Modifier) {
    val bmp = remember(photo) { PhotoUtil.toBitmap(photo) }
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(SoftBeige), contentAlignment = Alignment.Center) {
            Text("No photo", color = WarmGrey, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SareeCard(s: Saree, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        Column {
            SareePhoto(
                s.photo,
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.85f)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            )
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    s.name,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Charcoal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    sareeRupee(s.price),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Burgundy
                )
                Text(
                    if (s.stock > 0) "Stock: ${s.stock}" else "Out of stock",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (s.stock > 0) StatusPaid else StatusPending
                )
            }
        }
    }
}

// ---------------- 3. Saree details ----------------

@Composable
private fun SareeDetail(
    saree: Saree,
    deleting: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(Ivory)) {
        SareeHeader("Saree details", SareeCategory.fromKey(saree.category)?.label ?: "", onBack)
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SareePhoto(
                saree.photo,
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.9f)
                    .clip(RoundedCornerShape(24.dp))
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        saree.name,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = Burgundy
                    )
                    Spacer(Modifier.height(12.dp))
                    DetailLine("Price", sareeRupee(saree.price), Burgundy)
                    DetailLine(
                        "Stock quantity",
                        if (saree.stock > 0) "${saree.stock}" else "Out of stock",
                        if (saree.stock > 0) StatusPaid else StatusPending
                    )
                    if (saree.updatedBy.isNotBlank()) {
                        DetailLine("Last updated by", saree.updatedBy, WarmGrey)
                    }
                }
            }
            Button(
                onClick = onEdit,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Ivory),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.Default.Edit, null)
                Spacer(Modifier.width(8.dp))
                Text("Edit saree", fontSize = 16.sp)
            }
            // NEW: Delete saree, directly below Edit saree
            Button(
                onClick = { confirmDelete = true },
                enabled = !deleting,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeleteRed,
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.Default.Delete, null)
                Spacer(Modifier.width(8.dp))
                Text(if (deleting) "Deleting…" else "Delete saree", fontSize = 16.sp)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete saree") },
            text = { Text("Are you sure you want to delete this saree?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Delete", color = DeleteRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = WarmGrey)
                }
            }
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 14.sp, color = WarmGrey)
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

// ---------------- Add / Edit form ----------------

@Composable
private fun SareeForm(
    title: String,
    initial: Saree?,
    saving: Boolean,
    onSave: (name: String, price: Long, stock: Int, photo: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var price by remember { mutableStateOf(initial?.price?.toString() ?: "") }
    var stock by remember { mutableStateOf(initial?.stock?.toString() ?: "") }
    var newPhoto by remember { mutableStateOf<String?>(null) }

    fun gotPhoto(text: String?) {
        if (text == null) {
            Toast.makeText(context, "Could not use this photo", Toast.LENGTH_SHORT).show()
        } else {
            newPhoto = text
        }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) { PhotoUtil.fromUri(context, uri) }
                gotPhoto(text)
            }
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) { PhotoUtil.fromBitmap(bmp) }
                gotPhoto(text)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = Ivory) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    title,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = Burgundy
                )

                SareePhoto(
                    newPhoto ?: initial?.photo ?: "",
                    Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { gallery.launch("image/*") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Gallery", color = Burgundy) }
                    OutlinedButton(
                        onClick = { camera.launch(null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Camera", color = Burgundy) }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Saree name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { v -> price = v.filter { it.isDigit() }.take(8) },
                    label = { Text("Price (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stock,
                    onValueChange = { v -> stock = v.filter { it.isDigit() }.take(6) },
                    label = { Text("Stock quantity") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onSave(
                            name,
                            price.toLongOrNull() ?: 0L,
                            stock.toIntOrNull() ?: 0,
                            newPhoto
                        )
                    },
                    enabled = !saving,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Burgundy,
                        contentColor = Ivory
                    ),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text(if (saving) "Saving…" else "Save", fontSize = 16.sp)
                }
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel", color = WarmGrey)
                }
            }
        }
    }
}