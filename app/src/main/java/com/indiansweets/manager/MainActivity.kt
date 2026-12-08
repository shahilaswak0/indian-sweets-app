
package com.indiansweets.manager

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Product(val name: String, val rate: Double)
data class Entry(val type: String, val amount: Double, val method: String, val date: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { IndianSweetsApp(this) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IndianSweetsApp(context: Context) {
    val prefs = remember {
        context.getSharedPreferences("indian_sweets", Context.MODE_PRIVATE)
    }

    val products = remember {
        mutableStateListOf<Product>().apply {
            val data = prefs.getString("products", null)
            if (data == null) {
                addAll(listOf(
                    Product("Calicut Halwa", 300.0),
                    Product("Black Halwa", 350.0),
                    Product("Ghee Cake", 400.0),
                    Product("Mixture", 200.0),
                    Product("Banana Chips", 250.0)
                ))
            } else {
                val arr = JSONArray(data)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(Product(o.getString("name"), o.getDouble("rate")))
                }
            }
        }
    }

    val entries = remember {
        mutableStateListOf<Entry>().apply {
            val arr = JSONArray(prefs.getString("entries", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(Entry(
                    o.getString("type"),
                    o.getDouble("amount"),
                    o.getString("method"),
                    o.getString("date")
                ))
            }
        }
    }

    fun saveProducts() {
        val arr = JSONArray()
        products.forEach {
            arr.put(JSONObject().put("name", it.name).put("rate", it.rate))
        }
        prefs.edit().putString("products", arr.toString()).apply()
    }

    fun saveEntries() {
        val arr = JSONArray()
        entries.forEach {
            arr.put(JSONObject()
                .put("type", it.type)
                .put("amount", it.amount)
                .put("method", it.method)
                .put("date", it.date))
        }
        prefs.edit().putString("entries", arr.toString()).apply()
    }

    val today = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    var selected by remember { mutableStateOf<Product?>(null) }
    var grams by remember { mutableStateOf("500") }
    var showProductDialog by remember { mutableStateOf(false) }
    var showEntryDialog by remember { mutableStateOf(false) }
    var entryType by remember { mutableStateOf("Expense") }
    var newName by remember { mutableStateOf("") }
    var newRate by remember { mutableStateOf("") }
    var entryAmount by remember { mutableStateOf("") }
    var payment by remember { mutableStateOf("Cash") }

    val todayEntries = entries.filter { it.date == today }
    val cash = todayEntries.filter {
        it.type == "Sale" && it.method == "Cash"
    }.sumOf { it.amount }
    val upi = todayEntries.filter {
        it.type == "Sale" && it.method == "UPI"
    }.sumOf { it.amount }
    val expenses = todayEntries.filter {
        it.type == "Expense"
    }.sumOf { it.amount }
    val purchases = todayEntries.filter {
        it.type == "Purchase"
    }.sumOf { it.amount }
    val totalSales = cash + upi
    val balance = totalSales - expenses - purchases

    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(title = { Text("Indian Sweets 🍬") })
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text("DAILY CLOSING REPORT", style = MaterialTheme.typography.titleMedium)
                    Text("Date: $today")
                    Card {
                        Column(Modifier.padding(16.dp)) {
                            Text("Cash sales: ₹${"%.2f".format(cash)}")
                            Text("UPI sales: ₹${"%.2f".format(upi)}")
                            Text("Total sales: ₹${"%.2f".format(totalSales)}")
                            Text("Expenses: ₹${"%.2f".format(expenses)}")
                            Text("Purchases: ₹${"%.2f".format(purchases)}")
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            Text(
                                "Closing balance: ₹${"%.2f".format(balance)}",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                }

                item {
                    Text("BILLING", style = MaterialTheme.typography.titleMedium)
                    Text("Select an item")
                }

                items(products) { product ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = product }
                    ) {
                        Row(
                            Modifier.padding(14.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(product.name)
                            Text("₹${product.rate}/kg")
                        }
                    }
                }

                item {
                    selected?.let { product ->
                        Text("Selected: ${product.name}")
                        OutlinedTextField(
                            value = grams,
                            onValueChange = { grams = it },
                            label = { Text("Weight in grams") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        val weight = grams.toDoubleOrNull() ?: 0.0
                        val amount = product.rate * weight / 1000.0
                        Text(
                            "Amount: ₹${"%.2f".format(amount)}",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { payment = "Cash" }) {
                                Text(if (payment == "Cash") "✓ Cash" else "Cash")
                            }
                            Button(onClick = { payment = "UPI" }) {
                                Text(if (payment == "UPI") "✓ UPI" else "UPI")
                            }
                        }
                        Button(
                            onClick = {
                                if (weight > 0 && amount > 0) {
                                    entries.add(Entry("Sale", amount, payment, today))
                                    saveEntries()
                                    selected = null
                                    grams = "500"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Complete Sale")
                        }
                    }
                }

                item {
                    HorizontalDivider()
                    Text("PRODUCT MANAGEMENT", style = MaterialTheme.typography.titleMedium)
                    Button(
                        onClick = { showProductDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add New Product")
                    }
                    Text("Your products and prices")
                }

                items(products) { product ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${product.name} — ₹${product.rate}/kg")
                        TextButton(onClick = {
                            products.remove(product)
                            saveProducts()
                        }) { Text("Delete") }
                    }
                }

                item {
                    HorizontalDivider()
                    Text("EXPENSES & PURCHASES", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            entryType = "Expense"
                            showEntryDialog = true
                        }) { Text("Add Expense") }
                        Button(onClick = {
                            entryType = "Purchase"
                            showEntryDialog = true
                        }) { Text("Add Purchase") }
                    }
                }
            }
        }

        if (showProductDialog) {
            AlertDialog(
                onDismissRequest = { showProductDialog = false },
                title = { Text("Add Product") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            label = { Text("Product name") }
                        )
                        OutlinedTextField(
                            value = newRate,
                            onValueChange = { newRate = it },
                            label = { Text("Price per kg (₹)") }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val rate = newRate.toDoubleOrNull()
                        if (newName.isNotBlank() && rate != null && rate > 0) {
                            products.add(Product(newName.trim(), rate))
                            saveProducts()
                            newName = ""
                            newRate = ""
                            showProductDialog = false
                        }
                    }) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { showProductDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showEntryDialog) {
            AlertDialog(
                onDismissRequest = { showEntryDialog = false },
                title = { Text("Add $entryType") },
                text = {
                    OutlinedTextField(
                        value = entryAmount,
                        onValueChange = { entryAmount = it },
                        label = { Text("Amount (₹)") }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        val amount = entryAmount.toDoubleOrNull()
                        if (amount != null && amount > 0) {
                            entries.add(Entry(entryType, amount, "-", today))
                            saveEntries()
                            entryAmount = ""
                            showEntryDialog = false
                        }
                    }) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { showEntryDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
