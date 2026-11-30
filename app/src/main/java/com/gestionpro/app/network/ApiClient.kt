package com.gestionpro.app.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object ApiClient {
    // URL temporal del túnel actual. Si Cloudflare genera otro dominio, reemplázalo aquí.
    const val BASE_URL = "https://polyphonic-wisdom-forming-difficulty.trycloudflare.com/gestionpro/api/"

    private suspend fun request(path: String, method: String = "GET", body: JSONObject? = null): String =
        withContext(Dispatchers.IO) {
            val connection = (URL(BASE_URL + path).openConnection() as HttpURLConnection)
            try {
                connection.requestMethod = method
                connection.connectTimeout = 15000
                connection.readTimeout = 20000
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.setRequestProperty("User-Agent", "GestionPro-Android/1.0")
                if (body != null) {
                    connection.doOutput = true
                    connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                if (code !in 200..299) throw Exception("HTTP $code: $response")
                response
            } finally {
                connection.disconnect()
            }
        }

    suspend fun getClientes() = JSONArray(request("clientes.php"))
    suspend fun getServicios() = JSONArray(request("servicios.php"))
    suspend fun getOrdenes() = JSONArray(request("ordenes.php"))

    suspend fun guardarCliente(nombre: String, telefono: String, correo: String, id: Int? = null): String {
        val json = JSONObject().put("nombre", nombre).put("telefono", telefono).put("correo", correo)
        return request("clientes.php", if (id == null) "POST" else "PUT", if (id != null) json.put("id", id) else json)
    }
    suspend fun eliminarCliente(id: Int) = request("clientes.php", "DELETE", JSONObject().put("id", id))

    suspend fun guardarServicio(nombre: String, descripcion: String, precio: Double, id: Int? = null): String {
        val json = JSONObject().put("nombre", nombre).put("descripcion", descripcion).put("precio", precio)
        return request("servicios.php", if (id == null) "POST" else "PUT", if (id != null) json.put("id", id) else json)
    }
    suspend fun eliminarServicio(id: Int) = request("servicios.php", "DELETE", JSONObject().put("id", id))

    suspend fun guardarOrden(clienteId: Int, servicioId: Int, fecha: String, descripcion: String, estado: String, id: Int? = null): String {
        val json = JSONObject()
            .put("cliente_id", clienteId).put("servicio_id", servicioId)
            .put("fecha", fecha).put("descripcion", descripcion).put("estado", estado)
        return request("ordenes.php", if (id == null) "POST" else "PUT", if (id != null) json.put("id", id) else json)
    }
    suspend fun eliminarOrden(id: Int) = request("ordenes.php", "DELETE", JSONObject().put("id", id))
}
