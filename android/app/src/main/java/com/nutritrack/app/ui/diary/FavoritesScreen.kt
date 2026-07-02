package com.nutritrack.app.ui.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.nutritrack.app.data.api.RetrofitClient
import com.nutritrack.app.data.model.Favorite
import com.nutritrack.app.ui.theme.NTColors
import kotlinx.coroutines.launch

/** FR19 - Quản lý món ăn yêu thích */
@Composable
fun FavoritesScreen(nav: NavHostController) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val scope = rememberCoroutineScope()
    var favorites by remember { mutableStateOf<List<Favorite>>(emptyList()) }
    var refreshKey by remember { mutableStateOf(0) }

    LaunchedEffect(refreshKey) {
        try {
            val resp = api.getFavorites()
            if (resp.isSuccessful) favorites = resp.body()?.favorites ?: emptyList()
        } catch (_: Exception) { }
    }

    Column(Modifier.fillMaxSize().background(NTColors.Bg).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.Filled.ArrowBack, contentDescription = null) }
            Text("Món ăn yêu thích", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }

        if (favorites.isEmpty()) {
            Text("Bạn chưa có món ăn yêu thích nào. Hãy thêm từ màn hình tìm kiếm thực phẩm.", color = NTColors.Sub)
        }

        LazyColumn {
            items(favorites) { f ->
                Surface(
                    color = androidx.compose.ui.graphics.Color(0xFFF3F4F6),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(f.name, fontWeight = FontWeight.SemiBold)
                            Text("${f.calories.toInt()} kcal / ${f.serving_size ?: ""}", color = NTColors.Sub, fontSize = 12.sp)
                        }
                        IconButton(onClick = {
                            scope.launch { api.removeFavorite(f.id); refreshKey++ }
                        }) { Icon(Icons.Filled.Delete, contentDescription = "Xóa", tint = NTColors.Red) }
                    }
                }
            }
        }
    }
}
