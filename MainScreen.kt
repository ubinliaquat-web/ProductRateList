package com.productratelist.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.productratelist.data.Product
import com.productratelist.ui.theme.HeaderBrush
import java.text.DateFormat
import java.util.Date
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: MainViewModel = viewModel()) {
    val products by vm.products.collectAsStateWithLifecycle()
    val total by vm.totalCount.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val email by vm.email.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Product?>(null) }
    var deleting by remember { mutableStateOf<Product?>(null) }
    var showAccount by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar, Modifier.navigationBarsPadding()) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; showForm = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.navigationBarsPadding(),
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Add Product") }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Header(
                total = total,
                query = query,
                signedIn = email != null,
                onQuery = { vm.query.value = it },
                onAccount = { showAccount = true }
            )
            if (products.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (query.isBlank()) "No products yet.\nTap “Add Product” to start."
                        else "No product or company matches “$query”.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 120.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(products, key = { it.id }) { p ->
                        ProductCard(
                            p,
                            onEdit = { editing = p; showForm = true },
                            onDelete = { deleting = p }
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        ProductFormSheet(
            initial = editing,
            onDismiss = { showForm = false },
            onSave = { vm.save(it); showForm = false }
        )
    }

    deleting?.let { p ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete product?") },
            text = { Text("“${p.name}” by ${p.company} will be removed.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(p); deleting = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }

    if (showAccount) {
        AccountSheet(vm, onDismiss = { showAccount = false })
    }
}

@Composable
private fun Header(
    total: Int,
    query: String,
    signedIn: Boolean,
    onQuery: (String) -> Unit,
    onAccount: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(HeaderBrush)
            .statusBarsPadding()
            .padding(20.dp, 12.dp, 20.dp, 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Product Rate List",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    "$total product${if (total == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }
            IconButton(
                onClick = onAccount,
                modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.18f))
            ) {
                Icon(
                    Icons.Default.AccountCircle,
                    contentDescription = "Account and backup",
                    tint = if (signedIn) Color(0xFF9DF2C4) else Color.White
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        TextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Search by product or company") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton({ onQuery("") }) { Icon(Icons.Default.Close, "Clear") }
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun ProductCard(p: Product, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onEdit),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        p.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        p.company,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onEdit) { Icon(Icons.Default.Edit, "Edit", tint = MaterialTheme.colorScheme.primary) }
                IconButton(onDelete) { Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error) }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RateBox("Purchase", p.purchaseRate, Modifier.weight(1f))
                RateBox("Sale", p.saleRate, Modifier.weight(1f), highlight = true)
                RateBox("Unit / Carton", p.unitCartonRate, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RateBox(label: String, value: Double, modifier: Modifier, highlight: Boolean = false) {
    val bg = if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (highlight) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(bg).padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.7f), maxLines = 1)
        Text(
            rs(value),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductFormSheet(initial: Product?, onDismiss: () -> Unit, onSave: (Product) -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var company by remember { mutableStateOf(initial?.company ?: "") }
    var purchase by remember { mutableStateOf(initial?.let { plain(it.purchaseRate) } ?: "") }
    var sale by remember { mutableStateOf(initial?.let { plain(it.saleRate) } ?: "") }
    var unit by remember { mutableStateOf(initial?.let { plain(it.unitCartonRate) } ?: "") }
    var tried by remember { mutableStateOf(false) }

    fun rate(s: String): Double? = s.trim().toDoubleOrNull()?.takeIf { it >= 0 }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (initial == null) "Add Product" else "Edit Product",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                name, { name = it }, Modifier.fillMaxWidth(),
                label = { Text("Product Name") }, singleLine = true,
                isError = tried && name.isBlank(),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                company, { company = it }, Modifier.fillMaxWidth(),
                label = { Text("Company Name") }, singleLine = true,
                isError = tried && company.isBlank(),
                shape = RoundedCornerShape(14.dp)
            )
            RateField("Purchase Rate (PKR)", purchase, { purchase = it }, tried && rate(purchase) == null)
            RateField("Sale Rate (PKR)", sale, { sale = it }, tried && rate(sale) == null)
            RateField("Per Unit / Carton Rate (PKR)", unit, { unit = it }, tried && rate(unit) == null)
            if (tried) {
                Text(
                    "Please fill every field. Rates must be numbers.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Button(
                onClick = {
                    tried = true
                    val pr = rate(purchase); val sr = rate(sale); val ur = rate(unit)
                    if (name.isNotBlank() && company.isNotBlank() && pr != null && sr != null && ur != null) {
                        onSave(
                            Product(
                                id = initial?.id ?: UUID.randomUUID().toString(),
                                name = name.trim(),
                                company = company.trim(),
                                purchaseRate = pr,
                                saleRate = sr,
                                unitCartonRate = ur,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) { Text(if (initial == null) "Save Product" else "Update Product") }
        }
    }
}

@Composable
private fun RateField(label: String, value: String, onChange: (String) -> Unit, error: Boolean) {
    OutlinedTextField(
        value = value,
        onValueChange = { s -> if (s.all { it.isDigit() || it == '.' }) onChange(s) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        prefix = { Text("Rs. ") },
        singleLine = true,
        isError = error,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountSheet(vm: MainViewModel, onDismiss: () -> Unit) {
    val email by vm.email.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val last by vm.lastSync.collectAsStateWithLifecycle()
    var confirmRestore by remember { mutableStateOf(false) }

    val signIn = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        vm.onSignInResult(it.data)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Google Drive Backup", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())

            if (email == null) {
                Text(
                    "Sign in with your Gmail account to back up your products to your private Google Drive " +
                        "app folder. The app keeps working offline either way.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { signIn.launch(vm.signInIntent()) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("Sign in with Google") }
            } else {
                Text(email ?: "", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    if (last == 0L) "Not synced yet"
                    else "Last sync: " + DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(last)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = vm::syncNow, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)
                ) { Text("Sync now") }
                OutlinedButton(
                    onClick = vm::backupNow, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)
                ) { Text("Back up now (overwrite Drive)") }
                OutlinedButton(
                    onClick = { confirmRestore = true }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)
                ) { Text("Restore from Drive (overwrite phone)") }
                TextButton(onClick = { vm.signOut(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Sign out", color = MaterialTheme.colorScheme.error)
                }
                Text(
                    "Changes sync automatically whenever internet is available.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text("Restore from Drive?") },
            text = { Text("All products on this phone will be replaced by the Google Drive backup.") },
            confirmButton = {
                TextButton(onClick = { confirmRestore = false; vm.restore() }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text("Cancel") } }
        )
    }
}
