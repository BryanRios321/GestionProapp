package com.gestionpro.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.gestionpro.app.network.ApiClient
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GestionProApp() }
    }
}

private data class Cliente(val id:Int, val nombre:String, val telefono:String, val correo:String)
private data class Servicio(val id:Int, val nombre:String, val descripcion:String, val precio:Double)
private data class Orden(val id:Int, val clienteId:Int, val servicioId:Int, val fecha:String, val descripcion:String, val estado:String, val clienteNombre:String, val servicioNombre:String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GestionProApp() {
    var logged by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("admin@gestionpro.com") }
    var password by remember { mutableStateOf("") }
    var loginError by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("Inicio") }
    var clientes by remember { mutableStateOf(listOf<Cliente>()) }
    var servicios by remember { mutableStateOf(listOf<Servicio>()) }
    var ordenes by remember { mutableStateOf(listOf<Orden>()) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    suspend fun refresh() {
        loading = true
        try {
            val c = ApiClient.getClientes()
            val s = ApiClient.getServicios()
            val o = ApiClient.getOrdenes()
            clientes = (0 until c.length()).map { c.getJSONObject(it).toCliente() }
            servicios = (0 until s.length()).map { s.getJSONObject(it).toServicio() }
            ordenes = (0 until o.length()).map { o.getJSONObject(it).toOrden() }
            message = "Datos sincronizados con MySQL"
        } catch (e: Exception) {
            message = "Error de conexión: ${e.message ?: "No se pudo conectar"}"
        } finally { loading = false }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF174A7E), secondary = androidx.compose.ui.graphics.Color(0xFF1D8A9B))) {
        if (!logged) {
            LoginScreen(email, { email = it }, password, { password = it }, loginError) {
                if (email.trim().equals("admin@gestionpro.com", true) && password == "Admin123") {
                    logged = true
                    scope.launch { refresh() }
                } else loginError = "Credenciales incorrectas"
            }
        } else {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Column { Text("GestiónPro", fontWeight = FontWeight.Bold); Text("Sistema de gestión", style = MaterialTheme.typography.labelSmall) } },
                        actions = { IconButton(onClick = { scope.launch { refresh() } }) { Icon(Icons.Default.Refresh, "Actualizar") } }
                    )
                },
                bottomBar = {
                    NavigationBar {
                        listOf("Inicio", "Clientes", "Servicios", "Órdenes").forEach { item ->
                            NavigationBarItem(
                                selected = tab == item,
                                onClick = { tab = item },
                                icon = { Icon(when(item) { "Inicio" -> Icons.Default.Home; "Clientes" -> Icons.Default.People; "Servicios" -> Icons.Default.Build; else -> Icons.Default.Assignment }, item) },
                                label = { Text(item) }
                            )
                        }
                    }
                }
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                    when(tab) {
                        "Inicio" -> HomeScreen(clientes.size, servicios.size, ordenes.size, loading, message, { scope.launch { refresh() } }, { tab = it })
                        "Clientes" -> ClientesScreen(clientes, { scope.launch { refresh() } }, { msg -> message = msg })
                        "Servicios" -> ServiciosScreen(servicios, { scope.launch { refresh() } }, { msg -> message = msg })
                        "Órdenes" -> OrdenesScreen(ordenes, clientes, servicios, { scope.launch { refresh() } }, { msg -> message = msg })
                    }
                }
            }
        }
    }
}

private fun JSONObject.toCliente() = Cliente(optInt("id"), optString("nombre"), optString("telefono"), optString("correo"))
private fun JSONObject.toServicio() = Servicio(optInt("id"), optString("nombre"), optString("descripcion"), optDouble("precio"))
private fun JSONObject.toOrden() = Orden(optInt("id"), optInt("cliente_id"), optInt("servicio_id"), optString("fecha"), optString("descripcion"), optString("estado"), optString("cliente_nombre"), optString("servicio_nombre"))

@Composable
private fun LoginScreen(email:String, onEmail:(String)->Unit, password:String, onPassword:(String)->Unit, error:String, onLogin:()->Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Card(shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(6.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon(Icons.Default.Business, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                Text("GestiónPro", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Inicia sesión para continuar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(email, onEmail, label = { Text("Correo electrónico") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(password, onPassword, label = { Text("Contraseña") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                Button(onClick = onLogin, modifier = Modifier.fillMaxWidth()) { Text("Iniciar sesión") }
                Text("Acceso de demostración: admin@gestionpro.com / Admin123", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun HomeScreen(c:Int, s:Int, o:Int, loading:Boolean, message:String, refresh:()->Unit, navigate:(String)->Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Panel principal", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Resumen de tu negocio")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryCard("Clientes", c.toString(), Icons.Default.People, Modifier.weight(1f)) { navigate("Clientes") }
            SummaryCard("Servicios", s.toString(), Icons.Default.Build, Modifier.weight(1f)) { navigate("Servicios") }
            SummaryCard("Órdenes", o.toString(), Icons.Default.Assignment, Modifier.weight(1f)) { navigate("Órdenes") }
        }
        Button(onClick = refresh, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
            if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(Icons.Default.CloudSync, null)
            Spacer(Modifier.width(8.dp)); Text(if (loading) "Conectando..." else "Sincronizar con MySQL")
        }
        if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodyMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Estado del sistema", fontWeight = FontWeight.Bold)
                Text("Servidor: Apache + PHP")
                Text("Base de datos: MySQL (gestionpro)")
                Text("Conexión: Cloudflare Tunnel")
            }
        }
    }
}
@Composable
private fun SummaryCard(title:String, value:String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier:Modifier, onClick:()->Unit) {
    Card(modifier) { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(title, style = MaterialTheme.typography.labelMedium)
        TextButton(onClick) { Text("Ver") }
    } }
}

@Composable
private fun ClientesScreen(items:List<Cliente>, refresh:()->Unit, report:(String)->Unit) {
    var editing by remember { mutableStateOf<Cliente?>(null) }
    var show by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Clientes", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = { editing = null; show = true }) { Icon(Icons.Default.Add, null); Text("Nuevo") }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
            items(items, key = { it.id }) { item ->
                Card(Modifier.fillMaxWidth()) { Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(item.nombre, fontWeight = FontWeight.Bold); Text(item.telefono); Text(item.correo, style = MaterialTheme.typography.bodySmall) }
                    IconButton(onClick = { editing = item; show = true }) { Icon(Icons.Default.Edit, "Editar") }
                    IconButton(onClick = { scope.launch { try { ApiClient.eliminarCliente(item.id); report("Cliente eliminado"); refresh() } catch(e:Exception) { report(e.message ?: "Error") } } }) { Icon(Icons.Default.Delete, "Eliminar") }
                } }
            }
        }
    }
    if (show) ClienteDialog(editing, { show = false }, { n,t,c,id ->
        scope.launch { try { ApiClient.guardarCliente(n,t,c,id); report("Cliente guardado"); show = false; refresh() } catch(e:Exception) { report(e.message ?: "Error") } }
    })
}

@Composable
private fun ClienteDialog(item:Cliente?, dismiss:()->Unit, save:(String,String,String,Int?)->Unit) {
    var n by remember { mutableStateOf(item?.nombre ?: "") }; var t by remember { mutableStateOf(item?.telefono ?: "") }; var c by remember { mutableStateOf(item?.correo ?: "") }
    AlertDialog(onDismissRequest=dismiss, title={ Text(if(item==null) "Nuevo cliente" else "Editar cliente") }, text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(n,{n=it},label={Text("Nombre")})
            OutlinedTextField(t,{t=it},label={Text("Teléfono")})
            OutlinedTextField(c,{c=it},label={Text("Correo")})
        }
    }, confirmButton={ Button(onClick={ if(n.isNotBlank()) save(n,t,c,item?.id) }) { Text("Guardar") } }, dismissButton={ TextButton(onClick=dismiss){Text("Cancelar")} })
}

@Composable
private fun ServiciosScreen(items:List<Servicio>, refresh:()->Unit, report:(String)->Unit) {
    var editing by remember { mutableStateOf<Servicio?>(null) }; var show by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Servicios", style=MaterialTheme.typography.headlineSmall, fontWeight=FontWeight.Bold, modifier=Modifier.weight(1f))
            Button(onClick={editing=null;show=true}) { Icon(Icons.Default.Add,null); Text("Nuevo") }
        }
        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp), modifier=Modifier.padding(top=10.dp)) {
            items(items,key={it.id}) { item ->
                Card(Modifier.fillMaxWidth()) { Row(Modifier.padding(12.dp), verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(item.nombre,fontWeight=FontWeight.Bold); Text(item.descripcion); Text("S/ %.2f".format(item.precio)) }
                    IconButton(onClick={editing=item;show=true}) { Icon(Icons.Default.Edit,"Editar") }
                    IconButton(onClick={ scope.launch { try { ApiClient.eliminarServicio(item.id); report("Servicio eliminado"); refresh() } catch(e:Exception){ report(e.message ?: "Error") } } }) { Icon(Icons.Default.Delete,"Eliminar") }
                } }
            }
        }
    }
    if(show) ServicioDialog(editing,{show=false}) { n,d,p,id ->
        scope.launch { try { ApiClient.guardarServicio(n,d,p,id); report("Servicio guardado"); show=false; refresh() } catch(e:Exception){report(e.message ?: "Error")} }
    }
}
@Composable
private fun ServicioDialog(item:Servicio?, dismiss:()->Unit, save:(String,String,Double,Int?)->Unit) {
    var n by remember { mutableStateOf(item?.nombre ?: "") }; var d by remember { mutableStateOf(item?.descripcion ?: "") }; var p by remember { mutableStateOf(item?.precio?.toString() ?: "0") }
    AlertDialog(onDismissRequest=dismiss,title={Text(if(item==null)"Nuevo servicio" else "Editar servicio")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(n,{n=it},label={Text("Nombre")})
            OutlinedTextField(d,{d=it},label={Text("Descripción")})
            OutlinedTextField(p,{p=it},label={Text("Precio")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
        }
    },confirmButton={Button(onClick={save(n,d,p.toDoubleOrNull() ?: 0.0,item?.id)}){Text("Guardar")}},dismissButton={TextButton(onClick=dismiss){Text("Cancelar")}})
}

@Composable
private fun OrdenesScreen(items:List<Orden>, clientes:List<Cliente>, servicios:List<Servicio>, refresh:()->Unit, report:(String)->Unit) {
    var editing by remember { mutableStateOf<Orden?>(null) }; var show by remember { mutableStateOf(false) }
    val scope= rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Órdenes de trabajo",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
            Button(onClick={editing=null;show=true}, enabled=clientes.isNotEmpty() && servicios.isNotEmpty()) { Icon(Icons.Default.Add,null); Text("Nueva") }
        }
        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.padding(top=10.dp)) {
            items(items,key={it.id}) { item ->
                Card(Modifier.fillMaxWidth()) { Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Orden #${item.id}",fontWeight=FontWeight.Bold)
                        Text("${item.clienteNombre.ifBlank { "Cliente #${item.clienteId}" }} · ${item.servicioNombre.ifBlank { "Servicio #${item.servicioId}" }}")
                        Text("${item.fecha} · ${item.estado}")
                        Text(item.descripcion,style=MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick={editing=item;show=true}) { Icon(Icons.Default.Edit,"Editar") }
                    IconButton(onClick={ scope.launch { try { ApiClient.eliminarOrden(item.id); report("Orden eliminada"); refresh() } catch(e:Exception){ report(e.message ?: "Error") } } }) { Icon(Icons.Default.Delete,"Eliminar") }
                } }
            }
        }
    }
    if(show) OrdenDialog(editing,clientes,servicios,{show=false}) { c,s,f,d,e,id ->
        scope.launch { try { ApiClient.guardarOrden(c,s,f,d,e,id); report("Orden guardada"); show=false; refresh() } catch(ex:Exception){report(ex.message ?: "Error")} }
    }
}
@Composable
private fun OrdenDialog(item:Orden?, clientes:List<Cliente>, servicios:List<Servicio>, dismiss:()->Unit, save:(Int,Int,String,String,String,Int?)->Unit) {
    var cliente by remember { mutableStateOf((item?.clienteId ?: clientes.firstOrNull()?.id ?: 0).toString()) }
    var servicio by remember { mutableStateOf((item?.servicioId ?: servicios.firstOrNull()?.id ?: 0).toString()) }
    var fecha by remember { mutableStateOf(item?.fecha ?: "2026-11-30") }
    var descripcion by remember { mutableStateOf(item?.descripcion ?: "") }
    var estado by remember { mutableStateOf(item?.estado ?: "Pendiente") }
    AlertDialog(onDismissRequest=dismiss,title={Text(if(item==null)"Nueva orden" else "Editar orden")},text={
        Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text("Cliente ID"); OutlinedTextField(cliente,{cliente=it},singleLine=true)
            Text("Servicio ID"); OutlinedTextField(servicio,{servicio=it},singleLine=true)
            OutlinedTextField(fecha,{fecha=it},label={Text("Fecha (AAAA-MM-DD)")})
            OutlinedTextField(descripcion,{descripcion=it},label={Text("Descripción")})
            OutlinedTextField(estado,{estado=it},label={Text("Estado")})
        }
    },confirmButton={Button(onClick={save(cliente.toIntOrNull()?:0,servicio.toIntOrNull()?:0,fecha,descripcion,estado,item?.id)}){Text("Guardar")}},dismissButton={TextButton(onClick=dismiss){Text("Cancelar")}})
}
