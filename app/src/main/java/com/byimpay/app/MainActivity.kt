package com.byimpay.app

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import java.text.NumberFormat
import java.util.Locale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.UUID

private val Ink = Color(0xFF090909)
private val Panel = Color(0xFF171717)
private val Red = Color(0xFFFF3030)
private val Muted = Color(0xFFAAAAAA)
private val Warn = Color(0xFFFFC078)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ByImPayApp() }
    }
}

@Composable
private fun ByImPayApp() {
    val context = LocalContext.current
    val store = remember { PaymentStore(context.applicationContext) }
    var payments by remember { mutableStateOf(store.load()) }
    var tab by rememberSaveable { mutableStateOf("Beranda") }
    var activeId by rememberSaveable { mutableStateOf<String?>(null) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }

    fun update(list: List<Payment>) {
        payments = list
        store.save(list)
    }

    // Detak per detik untuk hitung mundur dan kedaluwarsa.
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            val refreshed = payments.map { it.refreshed(now) }
            if (refreshed != payments) update(refreshed)
            delay(1000)
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Red,
            onPrimary = Color.White,
            background = Ink,
            surface = Panel,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    listOf(
                        "Beranda" to Icons.Default.QrCode2,
                        "Riwayat" to Icons.Default.History,
                        "Pengaturan" to Icons.Default.Settings
                    ).forEach { (name, icon) ->
                        NavigationBarItem(
                            selected = tab == name,
                            onClick = { tab = name },
                            icon = { Icon(icon, null) },
                            label = { Text(name) }
                        )
                    }
                }
            }
        ) { padding ->
            key(tab) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Header()
                    when (tab) {
                        "Riwayat" -> HistoryScreen(payments) { payment ->
                            activeId = payment.id
                            tab = "Beranda"
                        }
                        "Pengaturan" -> SettingsScreen(payments.isNotEmpty()) {
                            activeId = null
                            update(emptyList())
                        }
                        else -> HomeScreen(
                            payments = payments,
                            active = payments.firstOrNull { it.id == activeId },
                            now = now,
                            onCreate = { amount ->
                                val payment = Payment(
                                    id = "BYIM-" + UUID.randomUUID(),
                                    amount = amount,
                                    createdAt = System.currentTimeMillis()
                                )
                                update(listOf(payment) + payments)
                                activeId = payment.id
                            },
                            onSettle = { id ->
                                val time = System.currentTimeMillis()
                                update(payments.map { if (it.id == id) it.settled(time) else it })
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text("BY IM Pay", fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("MODE SIMULASI", color = Warn, fontSize = 11.sp, letterSpacing = 2.sp)
        }
        Icon(Icons.Default.Security, contentDescription = null, tint = Red, modifier = Modifier.size(32.dp))
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun HomeScreen(
    payments: List<Payment>,
    active: Payment?,
    now: Long,
    onCreate: (Long) -> Unit,
    onSettle: (String) -> Unit
) {
    var amountText by rememberSaveable { mutableStateOf("10000") }
    val amount = amountText.toLongOrNull()

    Card {
        Text("TOTAL SIMULASI LUNAS", color = Muted, fontSize = 11.sp)
        Text(rupiah(totalPaid(payments)), fontSize = 30.sp, fontWeight = FontWeight.Bold)
    }
    Text("QR ini BUKAN QRIS dan tidak dapat menerima pembayaran.", color = Warn, fontSize = 13.sp)
    OutlinedTextField(
        value = amountText,
        onValueChange = { amountText = it.filter(Char::isDigit).take(9) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Nominal simulasi") },
        prefix = { Text("Rp ") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        isError = !isValidAmount(amount),
        supportingText = { Text("${rupiah(MIN_AMOUNT)} sampai ${rupiah(MAX_AMOUNT)}") }
    )
    Button(
        onClick = { amount?.let(onCreate) },
        enabled = isValidAmount(amount),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("BUAT QR SIMULASI", fontWeight = FontWeight.Bold)
    }

    active?.let { payment ->
        Card {
            Text(rupiah(payment.amount), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(payment.status.label, color = if (payment.status == Status.PENDING) Warn else Muted)
            if (payment.status == Status.PENDING) {
                val bitmap = remember(payment.id) { createQrBitmap(payment.payload) }
                val left = ((payment.expiresAt - now) / 1000).coerceAtLeast(0)
                Surface(color = Color.White, shape = RoundedCornerShape(12.dp), modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Image(bitmap.asImageBitmap(), contentDescription = "QR simulasi", modifier = Modifier.padding(12.dp).size(220.dp))
                }
                Text("Berlaku %02d:%02d".format(left / 60, left % 60), modifier = Modifier.align(Alignment.CenterHorizontally))
                OutlinedButton(onClick = { onSettle(payment.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Simulasikan pembayaran")
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(payments: List<Payment>, onOpen: (Payment) -> Unit) {
    Text("Riwayat simulasi", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    if (payments.isEmpty()) Text("Belum ada transaksi.", color = Muted)
    val formatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")) }
    payments.forEach { payment ->
        Surface(onClick = { onOpen(payment) }, color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text(rupiah(payment.amount), fontWeight = FontWeight.Bold)
                Text(payment.status.label + " • " + formatter.format(Date(payment.createdAt)), color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SettingsScreen(canClear: Boolean, onClear: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Card {
        Text("Pembayaran sungguhan belum aktif", color = Red, fontWeight = FontWeight.Bold)
        Text("QRIS asli memerlukan akun merchant yang disetujui penyedia pembayaran resmi. Jangan gunakan aplikasi ini untuk meminta uang.", fontSize = 13.sp)
    }
    OutlinedButton(onClick = { confirm = true }, enabled = canClear, modifier = Modifier.fillMaxWidth()) {
        Text("Hapus riwayat simulasi")
    }
    Text("Versi 1.2.0 • com.byimpay.app", color = Muted, fontSize = 11.sp)
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Hapus riwayat?") },
            text = { Text("Semua transaksi simulasi di perangkat ini akan dihapus.") },
            confirmButton = { TextButton(onClick = { onClear(); confirm = false }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal") } }
        )
    }
}

private fun createQrBitmap(text: String): Bitmap {
    val matrix = MultiFormatWriter().encode(text, BarcodeFormat.QR_CODE, 600, 600)
    val bitmap = Bitmap.createBitmap(600, 600, Bitmap.Config.ARGB_8888)
    for (x in 0 until 600) {
        for (y in 0 until 600) {
            bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }
    return bitmap
}

private fun rupiah(value: Long): String =
    NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(value).replace(",00", "")
