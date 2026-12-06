package com.sushitime.admin

import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sushitime.admin.data.AdminBackend
import com.sushitime.admin.data.AdminCategory
import com.sushitime.admin.data.AdminOrder
import com.sushitime.admin.data.AdminOrderItem
import com.sushitime.admin.data.AdminProduct
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.util.Locale

private val Bg = Color(0xFF0D0D0F)
private val Panel = Color(0xFF1B1B1F)
private val PanelRaised = Color(0xFF2A2A2E)
private val Orange = Color(0xFFFF6A2A)
private val TextMain = Color(0xFFF5F5F5)
private val TextSub = Color(0xFFB9B9BE)
private val TextDim = Color(0xFF85858D)
private val Green = Color(0xFF4CAF83)
private val Red = Color(0xFFE36B6B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Orange,
                onPrimary = Bg,
                background = Bg,
                surface = Panel,
                onSurface = TextMain
            )) {
                AdminApp(applicationContext)
            }
        }
    }
}

@Composable
private fun AdminApp(context: android.content.Context) {
    val backend = remember {
        runCatching {
            require(BuildConfig.SUPABASE_URL.startsWith("https://")) { "Не задан SUPABASE_URL." }
            require(BuildConfig.SUPABASE_PUBLISHABLE_KEY.startsWith("sb_publishable_")) {
                "Не задан SUPABASE_PUBLISHABLE_KEY."
            }
            AdminBackend(context)
        }.getOrNull()
    }
    if (backend == null) {
        MessageScreen(
            title = "Sushi_Time Admin",
            message = "Не настроено подключение к Supabase. Добавь SUPABASE_URL и SUPABASE_PUBLISHABLE_KEY в параметры сборки."
        )
    } else {
        AdminGate(backend)
    }
}

@Composable
private fun AdminGate(backend: AdminBackend) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var role by remember { mutableStateOf<String?>(null) }
    var email by remember { mutableStateOf("") }
    var isUnlocked by remember { mutableStateOf(false) }
    var showEmailActivation by remember { mutableStateOf(false) }
    var gateError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(backend) {
        try {
            backend.repository.awaitInitialization()
            if (backend.repository.currentUserId() != null) {
                val membership = backend.repository.loadMembership()
                if (membership != null && membership.isActive) {
                    role = membership.role
                    email = backend.repository.currentEmail().orEmpty()
                    // Debug builds always ask for the short local test credentials.
                    isUnlocked = !BuildConfig.DEBUG
                } else {
                    backend.repository.signOut()
                    gateError = "Для этого аккаунта не выданы права администратора."
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            gateError = "Не удалось восстановить сессию. Проверь подключение."
        } finally {
            loading = false
        }
    }

    when {
        loading -> LoadingScreen("Подключаемся к Sushi_Time…")
        BuildConfig.DEBUG && showEmailActivation -> AdminLoginScreen(
            backend = backend,
            initialMessage = gateError,
            onAuthorized = { newRole ->
                role = newRole
                email = backend.repository.currentEmail().orEmpty()
                isUnlocked = false
                showEmailActivation = false
                gateError = null
            }
        )
        BuildConfig.DEBUG -> AdminDebugLoginScreen(
            backend = backend,
            email = email,
            hasSession = role != null,
            activationError = gateError,
            onUnlocked = { freshRole ->
                role = freshRole
                isUnlocked = true
                gateError = null
            },
            onActivateEmail = {
                showEmailActivation = true
                gateError = null
            }
        )
        role == null -> AdminLoginScreen(
            backend = backend,
            initialMessage = gateError,
            onAuthorized = { newRole ->
                role = newRole
                email = backend.repository.currentEmail().orEmpty()
                isUnlocked = true
                gateError = null
            }
        )
        !isUnlocked -> LoadingScreen("Проверяем доступ…")
        else -> AdminDashboard(
            backend = backend,
            email = email,
            role = role.orEmpty(),
            onLogout = {
                if (BuildConfig.DEBUG) {
                    // In test builds this only locks the screen; the authenticated
                    // Supabase session remains stored in Android Keystore.
                    isUnlocked = false
                } else {
                    // Production logout clears the actual Supabase session.
                    scope.launch {
                        try {
                            backend.repository.signOut()
                            role = null
                            email = ""
                            isUnlocked = false
                        } catch (_: Exception) {
                            gateError = "Не удалось завершить сеанс. Попробуй ещё раз."
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun AdminDebugLoginScreen(
    backend: AdminBackend,
    email: String,
    hasSession: Boolean,
    activationError: String?,
    onUnlocked: (String) -> Unit,
    onActivateEmail: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(activationError) }

    Column(
        Modifier.fillMaxSize().background(Bg).verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(62.dp).background(
                androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF4A2517), Panel)),
                RoundedCornerShape(18.dp)
            ),
            contentAlignment = Alignment.Center
        ) { Text("🍣", fontSize = 32.sp) }
        Spacer(Modifier.height(22.dp))
        Text("Sushi_Time", color = TextMain, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("Панель управления", color = Orange, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Text("Вход администратора", color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        if (hasSession && email.isNotBlank()) {
            Text("Защищённая сессия: $email", color = Green, fontSize = 11.sp)
        }
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = login,
            onValueChange = { login = it.take(64); error = null },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !loading,
            label = { Text("Логин") },
            placeholder = { Text("admin") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            shape = RoundedCornerShape(14.dp)
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it.take(64); error = null },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !loading,
            label = { Text("Пароль") },
            placeholder = { Text("12345") },
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = RoundedCornerShape(14.dp)
        )
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(error.orEmpty(), color = Red, fontSize = 12.sp, lineHeight = 17.sp)
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                if (loading) return@Button
                if (!BuildConfig.DEBUG || login.trim() != "admin" || password != "12345") {
                    error = "Неверный логин или пароль."
                    return@Button
                }
                if (!hasSession) {
                    error = "Это устройство ещё не активировано для администрирования. Один раз выполни активацию по почте ниже."
                    return@Button
                }
                scope.launch {
                    loading = true
                    error = null
                    try {
                        val membership = backend.repository.loadMembership()
                        require(membership != null && membership.isActive) {
                            "Администраторский доступ отключён. Повтори активацию через почту."
                        }
                        onUnlocked(membership.role)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (exception: Exception) {
                        error = exception.message ?: "Не удалось проверить доступ."
                    } finally {
                        loading = false
                    }
                }
            },
            enabled = !loading && login.isNotBlank() && password.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Bg),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = Bg, strokeWidth = 2.dp)
            else Text("Войти", fontWeight = FontWeight.Bold)
        }
        TextButton(
            onClick = onActivateEmail,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) { Text("Первичная активация через почту", color = Orange) }
        Spacer(Modifier.height(8.dp))
        Text(
            "Логин и пароль работают в тестовой сборке. Почтовая активация требуется один раз на новом устройстве; далее используется этот вход. Доступ к данным всё равно проверяет Supabase.",
            color = TextDim,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun AdminLoginScreen(
    backend: AdminBackend,
    initialMessage: String?,
    onAuthorized: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var codeSent by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(initialMessage) }
    var note by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().background(Bg).verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(62.dp).background(
                androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF4A2517), Panel)),
                RoundedCornerShape(18.dp)
            ),
            contentAlignment = Alignment.Center
        ) { Text("🍣", fontSize = 32.sp) }
        Spacer(Modifier.height(22.dp))
        Text("Sushi_Time", color = TextMain, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("Панель управления", color = Orange, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Text(
            "Вход только для сотрудников, которым владелец выдал права администратора.",
            color = TextSub,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
        Spacer(Modifier.height(22.dp))
        OutlinedTextField(
            value = email,
            onValueChange = { email = it.take(254).trim(); error = null },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !loading && !codeSent,
            label = { Text("Рабочая почта") },
            placeholder = { Text("admin@example.com") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = RoundedCornerShape(14.dp)
        )
        if (codeSent) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.filter(Char::isDigit).take(12); error = null },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !loading,
                label = { Text("Код из письма") },
                placeholder = { Text("Код из письма") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                shape = RoundedCornerShape(14.dp)
            )
        }
        if (note != null) {
            Spacer(Modifier.height(10.dp))
            Text(note.orEmpty(), color = Green, fontSize = 12.sp)
        }
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(error.orEmpty(), color = Red, fontSize = 12.sp, lineHeight = 17.sp)
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                if (loading) return@Button
                scope.launch {
                    loading = true
                    error = null
                    try {
                        if (!codeSent) {
                            require(isValidEmail(email)) { "Проверь адрес электронной почты." }
                            backend.repository.sendEmailCode(email)
                            codeSent = true
                            note = "Код отправлен на ${email.trim().lowercase()}."
                        } else {
                            require(code.length in 6..12) { "Введи код из письма полностью (от 6 до 12 цифр)." }
                            backend.repository.verifyEmailCode(email, code)
                            val membership = backend.repository.loadMembership()
                            if (membership == null || !membership.isActive) {
                                backend.repository.signOut()
                                throw IllegalStateException("Доступ не выдан. Обратись к владельцу Sushi_Time.")
                            }
                            onAuthorized(membership.role)
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (exception: Exception) {
                        error = exception.message ?: "Не удалось выполнить вход."
                    } finally {
                        loading = false
                    }
                }
            },
            enabled = !loading && (if (codeSent) code.length in 6..12 else isValidEmail(email)),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Bg),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = Bg, strokeWidth = 2.dp)
            else Text(if (codeSent) "Подтвердить и войти" else "Отправить код", fontWeight = FontWeight.Bold)
        }
        if (codeSent) {
            TextButton(
                onClick = { codeSent = false; code = ""; note = null; error = null },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) { Text("Изменить почту", color = Orange) }
        }
    }
}

@Composable
private fun AdminDashboard(
    backend: AdminBackend,
    email: String,
    role: String,
    onLogout: () -> Unit
) {
    var tab by remember { mutableStateOf(0) }
    Column(Modifier.fillMaxSize().background(Bg)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Sushi_Time", color = TextMain, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                Text("АДМИНИСТРАТИВНАЯ ПАНЕЛЬ · ${roleLabel(role)}", color = TextDim, fontSize = 9.sp, letterSpacing = 0.8.sp)
            }
            TextButton(onClick = onLogout) {
                Text(if (BuildConfig.DEBUG) "Заблокировать" else "Выйти", color = Orange)
            }
        }
        Divider(color = PanelRaised)
        TabRow(selectedTabIndex = tab, containerColor = Bg, contentColor = Orange) {
            listOf("Заказы", "Товары", "Категории").forEachIndexed { index, label ->
                Tab(
                    selected = tab == index,
                    onClick = { tab = index },
                    text = { Text(label, fontSize = 12.sp, fontWeight = if (tab == index) FontWeight.Bold else FontWeight.Normal) }
                )
            }
        }
        when (tab) {
            0 -> OrdersScreen(backend)
            1 -> ProductsScreen(backend, canEdit = role == "owner" || role == "manager")
            else -> CategoriesScreen(backend, canEdit = role == "owner" || role == "manager")
        }
        Text(email, color = TextDim, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 5.dp))
    }
}

@Composable
private fun OrdersScreen(backend: AdminBackend) {
    val scope = rememberCoroutineScope()
    var orders by remember { mutableStateOf<List<AdminOrder>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<AdminOrder?>(null) }

    suspend fun refresh() {
        try {
            orders = backend.repository.loadOrders()
            error = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            error = "Не удалось загрузить заказы. Проверь доступ к базе."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(backend) {
        while (true) {
            refresh()
            delay(15_000)
        }
    }

    val pendingCount = orders.count { it.status == "pending" }
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Заказы", color = TextMain, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Новые: $pendingCount · Всего: ${orders.size}", color = TextSub, fontSize = 12.sp)
            }
            OutlinedButton(onClick = { scope.launch { loading = true; refresh() } }) {
                Text("Обновить", color = Orange, fontSize = 12.sp)
            }
        }
        if (error != null) Text(error.orEmpty(), color = Red, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
        if (loading && orders.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Orange)
            }
        } else if (orders.isEmpty()) {
            EmptyState("Пока нет заказов", "Новые заказы будут появляться здесь.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(orders, key = { it.id }) { order ->
                    OrderCard(
                        order = order,
                        onOpen = { selected = order },
                        onAccept = {
                            scope.launch {
                                try {
                                    backend.repository.updateOrderStatus(order.id, "confirmed")
                                    refresh()
                                } catch (_: Exception) {
                                    error = "Не удалось принять заказ. Обнови список и попробуй снова."
                                }
                            }
                        }
                    )
                }
            }
        }
    }
    selected?.let { order ->
        OrderDetailsDialog(
            backend = backend,
            order = order,
            onDismiss = { selected = null },
            onStatusUpdated = {
                scope.launch {
                    refresh()
                    selected = orders.firstOrNull { it.id == order.id }
                }
            }
        )
    }
}

@Composable
private fun OrderCard(order: AdminOrder, onOpen: () -> Unit, onAccept: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("#${order.id.take(8).uppercase()}", color = TextMain, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                StatusPill(order.status)
                Spacer(Modifier.width(6.dp))
                Text(order.createdAt.take(16).replace("T", " "), color = TextDim, fontSize = 10.sp)
            }
            Text(order.recipientName, color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("${fulfillmentLabel(order.fulfillmentMethod)} · ${order.recipientPhone}", color = TextSub, fontSize = 12.sp)
            Text(formatMoney(order.totalMinor ?: order.itemsSubtotalMinor), color = Orange, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            if (order.status == "pending") {
                Button(
                    onClick = onAccept,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Bg),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Принять заказ", fontWeight = FontWeight.Bold) }
            } else {
                Text("Открыть заказ →", color = Orange, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun StatusPill(status: String) {
    val color = when (status) {
        "pending" -> Orange
        "confirmed", "preparing" -> Color(0xFF77A8FF)
        "ready", "delivering" -> Color(0xFFB39DDB)
        "completed" -> Green
        "cancelled" -> Red
        else -> TextDim
    }
    Surface(color = color.copy(alpha = 0.14f), shape = CircleShape) {
        Text(statusLabel(status), color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
    }
}

@Composable
private fun OrderDetailsDialog(
    backend: AdminBackend,
    order: AdminOrder,
    onDismiss: () -> Unit,
    onStatusUpdated: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var lines by remember(order.id) { mutableStateOf<List<AdminOrderItem>>(emptyList()) }
    var loading by remember(order.id) { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }

    LaunchedEffect(order.id) {
        try {
            lines = backend.repository.loadOrderItems(order.id)
        } catch (_: Exception) {
            error = "Не удалось загрузить состав заказа."
        } finally {
            loading = false
        }
    }

    val next = nextStatus(order)
    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        containerColor = Panel,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Заказ #${order.id.take(8).uppercase()}", color = TextMain, fontWeight = FontWeight.Bold)
                StatusPill(order.status)
            }
        },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(order.recipientName, color = TextMain, fontWeight = FontWeight.SemiBold)
                Text(order.recipientPhone, color = TextSub)
                Text(fulfillmentLabel(order.fulfillmentMethod), color = Orange, fontWeight = FontWeight.SemiBold)
                if (order.fulfillmentMethod == "delivery") {
                    Text(order.addressLine.orEmpty(), color = TextSub)
                    val details = listOf(order.apartment, order.entrance, order.floor, order.intercom)
                        .filter { it.isNotBlank() }
                    if (details.isNotEmpty()) Text(details.joinToString(" · "), color = TextSub, fontSize = 12.sp)
                }
                Text("Оплата: ${paymentLabel(order.paymentPreference)}", color = TextSub, fontSize = 12.sp)
                if (order.restaurantComment.isNotBlank()) Text("Комментарий: ${order.restaurantComment}", color = TextSub, fontSize = 12.sp)
                if (order.courierComment.isNotBlank()) Text("Курьеру: ${order.courierComment}", color = TextSub, fontSize = 12.sp)
                Divider(color = PanelRaised)
                Text("Состав заказа", color = TextMain, fontWeight = FontWeight.Bold)
                if (loading) CircularProgressIndicator(color = Orange, modifier = Modifier.size(22.dp))
                else lines.forEach { line ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${line.productName} × ${line.quantity}", color = TextSub, modifier = Modifier.weight(1f), fontSize = 12.sp)
                        Text(formatMoney(line.lineTotalMinor), color = TextMain, fontSize = 12.sp)
                    }
                }
                if (error != null) Text(error.orEmpty(), color = Red, fontSize = 11.sp)
                Divider(color = PanelRaised)
                Row {
                    Text("Итого", color = TextMain, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(formatMoney(order.totalMinor ?: order.itemsSubtotalMinor), color = Orange, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            if (next != null) {
                Button(
                    enabled = !working && !loading,
                    onClick = {
                        scope.launch {
                            working = true
                            error = null
                            try {
                                backend.repository.updateOrderStatus(order.id, next)
                                onStatusUpdated()
                                onDismiss()
                            } catch (_: Exception) {
                                error = "Не удалось изменить статус заказа."
                            } finally { working = false }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Bg)
                ) { Text(statusActionLabel(next)) }
            } else {
                TextButton(onClick = onDismiss) { Text("Закрыть", color = Orange) }
            }
        },
        dismissButton = {
            if (next != null) TextButton(onClick = onDismiss) { Text("Закрыть", color = TextSub) }
        }
    )
}

@Composable
private fun ProductsScreen(backend: AdminBackend, canEdit: Boolean) {
    val scope = rememberCoroutineScope()
    var products by remember { mutableStateOf<List<AdminProduct>>(emptyList()) }
    var categories by remember { mutableStateOf<List<AdminCategory>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<AdminProduct?>(null) }
    var creating by remember { mutableStateOf(false) }

    suspend fun refresh() {
        try {
            products = backend.repository.loadProducts()
            categories = backend.repository.loadCategories()
            error = null
        } catch (_: Exception) {
            error = "Не удалось загрузить каталог. Проверь права менеджера."
        } finally { loading = false }
    }
    LaunchedEffect(backend) { refresh() }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Каталог", color = TextMain, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Роллы, сеты, суши и другие товары", color = TextSub, fontSize = 12.sp)
            }
            if (canEdit) Button(onClick = { creating = true }, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Bg)) {
                Text("+ Товар")
            }
        }
        if (error != null) Text(error.orEmpty(), color = Red, fontSize = 12.sp)
        if (!canEdit) Text("У этой роли нет прав на изменение каталога.", color = TextDim, fontSize = 12.sp)
        if (loading && products.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Orange) }
        } else if (products.isEmpty()) {
            EmptyState("Каталог пуст", "Добавь первую категорию и товар.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(products, key = { it.id }) { product ->
                    val categoryName = categories.firstOrNull { it.id == product.categoryId }?.name ?: product.categoryId
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(product.emoji.ifBlank { "🍣" }, fontSize = 28.sp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(product.name, color = TextMain, fontWeight = FontWeight.SemiBold)
                                    Text(categoryName, color = TextDim, fontSize = 11.sp)
                                }
                                Text(formatMoney(product.priceMinor), color = Orange, fontWeight = FontWeight.Bold)
                            }
                            if (product.description.isNotBlank()) Text(product.description, color = TextSub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(listOf(product.weightLabel, product.portionLabel).filter { it.isNotBlank() }.joinToString(" · "), color = TextDim, fontSize = 10.sp, modifier = Modifier.weight(1f))
                                Text(if (product.isAvailable) "В продаже" else "Скрыт", color = if (product.isAvailable) Green else Red, fontSize = 10.sp)
                                if (canEdit) TextButton(onClick = { editing = product }) { Text("Изменить", color = Orange, fontSize = 11.sp) }
                            }
                            if (canEdit) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Показывать покупателям", color = TextSub, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = product.isAvailable,
                                        onCheckedChange = { enabled ->
                                            scope.launch {
                                                try {
                                                    backend.repository.updateProductAvailability(product.id, enabled)
                                                    refresh()
                                                } catch (_: Exception) { error = "Не удалось изменить доступность товара." }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        ProductEditorDialog(
            backend = backend,
            product = editing,
            categories = categories,
            onDismiss = { creating = false; editing = null },
            onSave = { value ->
                scope.launch {
                    try {
                        backend.repository.saveProduct(value)
                        creating = false
                        editing = null
                        refresh()
                    } catch (_: Exception) {
                        error = "Не удалось сохранить товар. Проверь название, цену и права доступа."
                    }
                }
            }
        )
    }
}

@Composable
private fun ProductEditorDialog(
    backend: AdminBackend,
    product: AdminProduct?,
    categories: List<AdminCategory>,
    onDismiss: () -> Unit,
    onSave: (AdminProduct) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var id by remember(product?.id) { mutableStateOf(product?.id ?: "item-${System.currentTimeMillis()}") }
    var name by remember(product?.id) { mutableStateOf(product?.name.orEmpty()) }
    var description by remember(product?.id) { mutableStateOf(product?.description.orEmpty()) }
    var price by remember(product?.id) { mutableStateOf(product?.priceMinor?.div(100)?.toString().orEmpty()) }
    var weight by remember(product?.id) { mutableStateOf(product?.weightLabel.orEmpty()) }
    var portion by remember(product?.id) { mutableStateOf(product?.portionLabel.orEmpty()) }
    var emoji by remember(product?.id) { mutableStateOf(product?.emoji ?: "🍣") }
    var categoryId by remember(product?.id, categories) { mutableStateOf(product?.categoryId ?: categories.firstOrNull()?.id.orEmpty()) }
    var available by remember(product?.id) { mutableStateOf(product?.isAvailable ?: true) }
    var imageStoragePath by remember(product?.id) { mutableStateOf(product?.imageStoragePath) }
    var imagePreview by remember(product?.id) { mutableStateOf<Bitmap?>(null) }
    var uploadingImage by remember { mutableStateOf(false) }
    var categoryMenu by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                uploadingImage = true
                localError = null
                try {
                    val mimeType = context.contentResolver.getType(uri)?.substringBefore(';')?.lowercase().orEmpty()
                    require(mimeType in setOf("image/jpeg", "image/png", "image/webp")) {
                        "Выбери изображение JPG, PNG или WebP."
                    }
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(8 * 1024)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= 5 * 1024 * 1024) {
                                    "Размер изображения не должен превышать 5 МБ."
                                }
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        } ?: error("Не удалось открыть выбранное изображение.")
                    }
                    val preview = withContext(Dispatchers.IO) {
                        val options = BitmapFactory.Options().apply { inSampleSize = 3 }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                    } ?: error("Файл не удалось распознать как изображение.")
                    val uploadedPath = backend.repository.uploadProductImage(id, bytes, mimeType)
                    imageStoragePath = uploadedPath
                    imagePreview = preview
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (exception: Exception) {
                    localError = exception.message ?: "Не удалось загрузить фотографию товара."
                } finally {
                    uploadingImage = false
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text(if (product == null) "Новый товар" else "Изменить товар", color = TextMain, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminField("ID товара", id, { id = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == '-' || ch == '_' } }, readOnly = product != null)
                AdminField("Название", name, { name = it })
                AdminField("Описание / состав", description, { description = it }, singleLine = false)
                AdminField("Цена, ₽", price, { price = it.filter(Char::isDigit) }, keyboard = KeyboardType.Number)
                Box {
                    OutlinedButton(onClick = { categoryMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(categories.firstOrNull { it.id == categoryId }?.name ?: "Выбери категорию", color = TextMain)
                    }
                    DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                        categories.filter { it.isActive }.forEach { category ->
                            DropdownMenuItem(text = { Text(category.name) }, onClick = { categoryId = category.id; categoryMenu = false })
                        }
                    }
                }
                AdminField("Вес, например 250 г", weight, { weight = it })
                AdminField("Порция, например 8 шт.", portion, { portion = it })
                AdminField("Эмодзи (запасной вариант)", emoji, { emoji = it.take(4) })

                Text("Фотография товара", color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                if (imagePreview != null) {
                    Image(
                        bitmap = imagePreview!!.asImageBitmap(),
                        contentDescription = "Фото товара",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(150.dp).padding(vertical = 3.dp)
                    )
                } else if (!imageStoragePath.isNullOrBlank()) {
                    Text("Фото уже загружено. Можно выбрать новое.", color = Green, fontSize = 11.sp)
                } else {
                    Text("Пока используется эмодзи. Добавь фотографию, чтобы она появилась в меню клиента.", color = TextDim, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = { imagePicker.launch("image/*") },
                    enabled = !uploadingImage,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (uploadingImage) {
                        CircularProgressIndicator(Modifier.size(16.dp), color = Orange, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Загружаем фото...", color = TextMain)
                    } else {
                        Text(if (imageStoragePath.isNullOrBlank()) "Выбрать фото из галереи" else "Заменить фотографию", color = TextMain)
                    }
                }
                Text("JPG, PNG или WebP · до 5 МБ", color = TextDim, fontSize = 10.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = available, onCheckedChange = { available = it })
                    Text("Товар доступен покупателям", color = TextSub, fontSize = 12.sp)
                }
                if (localError != null) Text(localError.orEmpty(), color = Red, fontSize = 11.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rubles = price.toLongOrNull()
                    if (id.isBlank() || name.trim().isBlank() || rubles == null || rubles <= 0L || categoryId.isBlank()) {
                        localError = "Укажи название, категорию и положительную цену."
                    } else {
                        onSave(AdminProduct(
                            id = id,
                            name = name.trim(),
                            description = description.trim(),
                            categoryId = categoryId,
                            priceMinor = rubles * 100L,
                            weightLabel = weight.trim(),
                            portionLabel = portion.trim(),
                            emoji = emoji.ifBlank { "🍣" },
                            sortOrder = product?.sortOrder ?: 0,
                            isAvailable = available,
                            imageStoragePath = imageStoragePath
                        ))
                    }
                },
                enabled = !uploadingImage,
                colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Bg)
            ) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена", color = TextSub) } }
    )
}

@Composable
private fun CategoriesScreen(backend: AdminBackend, canEdit: Boolean) {
    val scope = rememberCoroutineScope()
    var categories by remember { mutableStateOf<List<AdminCategory>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<AdminCategory?>(null) }
    var creating by remember { mutableStateOf(false) }

    suspend fun refresh() {
        try { categories = backend.repository.loadCategories(); error = null }
        catch (_: Exception) { error = "Не удалось загрузить категории." }
        finally { loading = false }
    }
    LaunchedEffect(backend) { refresh() }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Категории", color = TextMain, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Разделы каталога покупателя", color = TextSub, fontSize = 12.sp)
            }
            if (canEdit) Button(onClick = { creating = true }, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Bg)) {
                Text("+ Раздел")
            }
        }
        if (!canEdit) Text("У этой роли нет прав на изменение категорий.", color = TextDim, fontSize = 12.sp)
        if (error != null) Text(error.orEmpty(), color = Red, fontSize = 12.sp)
        if (loading && categories.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Orange) }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(categories, key = { it.id }) { category ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(category.name, color = TextMain, fontWeight = FontWeight.SemiBold)
                                Text(category.id, color = TextDim, fontSize = 10.sp)
                            }
                            Text(if (category.isActive) "Активна" else "Скрыта", color = if (category.isActive) Green else Red, fontSize = 10.sp)
                            if (canEdit) TextButton(onClick = { editing = category }) { Text("Изменить", color = Orange, fontSize = 11.sp) }
                        }
                    }
                }
            }
        }
    }
    if (creating || editing != null) {
        CategoryEditorDialog(
            category = editing,
            onDismiss = { creating = false; editing = null },
            onSave = { value ->
                scope.launch {
                    try {
                        backend.repository.saveCategory(value)
                        creating = false
                        editing = null
                        refresh()
                    } catch (_: Exception) { error = "Не удалось сохранить категорию. Проверь уникальность ID и названия." }
                }
            }
        )
    }
}

@Composable
private fun CategoryEditorDialog(
    category: AdminCategory?,
    onDismiss: () -> Unit,
    onSave: (AdminCategory) -> Unit
) {
    var id by remember(category?.id) { mutableStateOf(category?.id ?: "category-${System.currentTimeMillis()}") }
    var name by remember(category?.id) { mutableStateOf(category?.name.orEmpty()) }
    var active by remember(category?.id) { mutableStateOf(category?.isActive ?: true) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text(if (category == null) "Новая категория" else "Изменить категорию", color = TextMain) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminField("ID (латиница)", id, { id = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '-' || c == '_' } }, readOnly = category != null)
                AdminField("Название", name, { name = it })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("Показывать в приложении покупателя", color = TextSub, fontSize = 12.sp)
                }
                if (error != null) Text(error.orEmpty(), color = Red, fontSize = 11.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (id.isBlank() || name.trim().isBlank()) error = "Заполни ID и название."
                else onSave(AdminCategory(id, name.trim(), category?.sortOrder ?: 0, active))
            }, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Bg)) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена", color = TextSub) } }
    )
}

@Composable
private fun AdminField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboard: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    readOnly: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = singleLine,
        readOnly = readOnly,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
private fun LoadingScreen(message: String) {
    Box(Modifier.fillMaxSize().background(Bg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(color = Orange)
            Text(message, color = TextSub, fontSize = 13.sp)
        }
    }
}

@Composable
private fun MessageScreen(title: String, message: String) {
    Column(Modifier.fillMaxSize().background(Bg).padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text(title, color = TextMain, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(message, color = TextSub, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

@Composable
private fun EmptyState(title: String, message: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(title, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(message, color = TextDim, fontSize = 12.sp)
    }
}

private fun isValidEmail(value: String): Boolean {
    val email = value.trim().lowercase()
    return email.length <= 254 && Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$").matches(email)
}

private fun formatMoney(minor: Long): String =
    NumberFormat.getCurrencyInstance(Locale("ru", "RU")).format(minor / 100.0)

private fun roleLabel(role: String): String = when (role) {
    "owner" -> "ВЛАДЕЛЕЦ"
    "manager" -> "МЕНЕДЖЕР"
    "operator" -> "ОПЕРАТОР"
    else -> role.uppercase()
}

private fun fulfillmentLabel(value: String): String = when (value) {
    "delivery" -> "Доставка"
    "pickup" -> "Самовывоз"
    else -> value
}

private fun paymentLabel(value: String): String = when (value) {
    "cash_on_receipt" -> "Наличными при получении"
    "card_on_receipt" -> "Картой при получении"
    else -> value
}

private fun statusLabel(value: String): String = when (value) {
    "pending" -> "Новый"
    "confirmed" -> "Принят"
    "preparing" -> "Готовится"
    "ready" -> "Готов"
    "delivering" -> "В пути"
    "completed" -> "Завершён"
    "cancelled" -> "Отменён"
    else -> value
}

private fun statusActionLabel(value: String): String = when (value) {
    "confirmed" -> "Принять заказ"
    "preparing" -> "Начать готовить"
    "ready" -> "Отметить готовым"
    "delivering" -> "Передать курьеру"
    "completed" -> "Завершить заказ"
    else -> "Сменить статус"
}

private fun nextStatus(order: AdminOrder): String? = when (order.status) {
    "pending" -> "confirmed"
    "confirmed" -> "preparing"
    "preparing" -> "ready"
    "ready" -> if (order.fulfillmentMethod == "delivery") "delivering" else "completed"
    "delivering" -> "completed"
    else -> null
}
