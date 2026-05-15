package com.example.gramakhata

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.*

// =====================================================
// MODELS (Fixed for State Tracking)
// =====================================================

data class Transaction(
    val type: String,
    val amount: Int,
    val date: String
)

data class Customer(
    val name: String,
    val phone: String,
    // Use MutableState so Compose tracks changes to the balance value
    val balance: MutableState<Int> = mutableStateOf(0),
    val imageUri: String? = null,
    val transactions: MutableList<Transaction> = mutableListOf()
)

// =====================================================
// WHATSAPP HELPER
// =====================================================

fun sendWhatsAppReminder(context: Context, phone: String, name: String, amount: Int) {
    if (phone.isEmpty()) {
        Toast.makeText(context, "Customer phone number missing", Toast.LENGTH_SHORT).show()
        return
    }
    val cleanPhone = phone.replace("\\s".toRegex(), "")
    val message = "Namaskara 🙏\n\n$name avare,\n\nNimma baki amount ₹$amount ide.\n\nDayavittu payment madi.\n\nThank you 😊\n\n- Grama-Khata"
    val url = "https://wa.me/91$cleanPhone?text=${Uri.encode(message)}"

    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "WhatsApp not installed", Toast.LENGTH_SHORT).show()
    }
}

// =====================================================
// MAIN ACTIVITY
// =====================================================

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GramaKhataApp()
        }
    }
}

@Composable
fun GramaKhataApp() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "login") {
        composable("login") { LoginScreen(navController) }
        composable("create") { CreateAccountScreen(navController) }
        composable("forgot") { ForgotPasswordScreen(navController) }
        composable("home") { HomeScreen(navController) }
        composable("report") { ReportScreen(navController) }
        composable("help") { HelpScreen(navController) }
    }
}

// =====================================================
// SCREENS
// =====================================================

@Composable
fun LoginScreen(navController: NavHostController) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    AppBackground {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Grama-Khata", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
            Spacer(modifier = Modifier.height(30.dp))
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(15.dp))
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = { navController.navigate("home") },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
            ) { Text("Login") }
        }
    }
}

@Composable
fun HomeScreen(navController: NavHostController) {
    val context = LocalContext.current

    // The list itself is observable
    val customers = remember { mutableStateListOf<Customer>() }

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var searchText by remember { mutableStateOf("") }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> imageUri = uri }

    // IMPORTANT: totalDue is recalculated whenever any customer.balance.value changes
    val totalDue = customers.sumOf { it.balance.value }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Grama-Khata Dashboard", fontSize = 24.sp, fontWeight = FontWeight.Bold)

        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            Card(modifier = Modifier.weight(1f).padding(4.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Customers", fontSize = 12.sp)
                    Text("${customers.size}", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
            }
            Card(modifier = Modifier.weight(1f).padding(4.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Total Due", fontSize = 12.sp)
                    Text("₹ $totalDue", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.Red)
                }
            }
        }

        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            label = { Text("Search Customer") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(15.dp))
        Text("Quick Add Customer", fontWeight = FontWeight.SemiBold)

        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())

        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { launcher.launch("image/*") }) { Text("Photo") }
            Spacer(modifier = Modifier.width(10.dp))
            Button(onClick = {
                if (name.isNotEmpty() && phone.isNotEmpty()) {
                    customers.add(Customer(name = name, phone = phone, balance = mutableStateOf(0), imageUri = imageUri?.toString()))
                    name = ""; phone = ""; imageUri = null
                }
            }, modifier = Modifier.weight(1f)) { Text("Add Customer") }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val filteredCustomers = customers.filter { it.name.contains(searchText, true) }
        CustomerList(customers = filteredCustomers, context = context)
    }
}

@Composable
fun CustomerList(customers: List<Customer>, context: Context) {
    LazyColumn {
        items(customers.sortedByDescending { it.balance.value }) { customer ->
            var inputAmount by remember { mutableStateOf("") }

            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(customer.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text(customer.phone, fontSize = 14.sp)
                        }
                        Text(
                            "₹${customer.balance.value}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = if (customer.balance.value > 0) Color.Red else Color(0xFF2E7D32)
                        )
                    }

                    OutlinedTextField(
                        value = inputAmount,
                        onValueChange = { inputAmount = it },
                        label = { Text("Enter Amount") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        Button(
                            onClick = {
                                val amt = inputAmount.toIntOrNull() ?: 0
                                customer.balance.value += amt // Updates State -> Triggers Recomposition
                                inputAmount = ""
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("+ Due") }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = {
                                val amt = inputAmount.toIntOrNull() ?: 0
                                customer.balance.value -= amt // Updates State -> Triggers Recomposition
                                inputAmount = ""
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("- Paid") }
                    }

                    Button(
                        onClick = { sendWhatsAppReminder(context, customer.phone, customer.name, customer.balance.value) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                    ) { Text("Send WhatsApp Reminder") }
                }
            }
        }
    }
}

// =====================================================
// OTHER UI COMPONENTS (PLACEHOLDERS)
// =====================================================

@Composable
fun AppBackground(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFE8F5E9), Color.White)))) {
        content()
    }
}

@Composable
fun CreateAccountScreen(navController: NavHostController) { /* Same as your original */ }

@Composable
fun ForgotPasswordScreen(navController: NavHostController) { /* Same as your original */ }

@Composable
fun HelpScreen(navController: NavHostController) { /* Same as your original */ }

@Composable
fun ReportScreen(navController: NavHostController) { /* Same as your original */ }