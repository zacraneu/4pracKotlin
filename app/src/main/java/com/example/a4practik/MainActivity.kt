package com.example.a4practik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.a4practik.ui.theme._4practikTheme
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                SocialFeedScreen(this)
            }
        }
    }
}

data class SocialPost(
    val id: Int,
    val userId: Int,
    val title: String,
    val body: String,
    val avatarUrl: String
)

data class Comment(
    val postId: Int,
    val id: Int,
    val name: String,
    val body: String
)

sealed class LoadState {
    object Loading : LoadState()
    data class Ready(
        val avatar: String,
        val comments: List<Comment>
    ) : LoadState()

    data class Error(val msg: String) : LoadState()
}

data class PostUI(
    val post: SocialPost,
    val state: LoadState
)

@Composable
fun SocialFeedScreen(context: Context) {

    val scope = rememberCoroutineScope()
    var globalJob by remember { mutableStateOf<Job?>(null) }

    var posts by remember { mutableStateOf<List<PostUI>>(emptyList()) }
    var allComments by remember { mutableStateOf<List<Comment>>(emptyList()) }

    fun loadFeed() {
        globalJob?.cancel()

        globalJob = scope.launch {

            val loadedPosts = withContext(Dispatchers.IO) {
                loadPosts(context)
            }

            allComments = withContext(Dispatchers.IO) {
                loadComments(context)
            }

            posts = loadedPosts.map {
                PostUI(it, LoadState.Loading)
            }

            posts.forEach { postUI ->

                launch {

                    supervisorScope {

                        val avatarTask = async {
                            try {
                                delay(Random.nextLong(500, 1500))
                                if (Random.nextInt(100) < 15) error("Avatar error")
                                "COLOR_${postUI.post.userId}"   // имитация аватарки
                            } catch (e: Exception) {
                                throw e
                            }
                        }

                        val commentsTask = async {
                            try {
                                delay(Random.nextLong(700, 1800))
                                if (Random.nextInt(100) < 15) error("Comments error")
                                allComments.filter { it.postId == postUI.post.id }
                            } catch (e: Exception) {
                                throw e
                            }
                        }

                        try {
                            val avatar = avatarTask.await()
                            val comments = commentsTask.await()

                            posts = posts.map {
                                if (it.post.id == postUI.post.id)
                                    it.copy(state = LoadState.Ready(avatar, comments))
                                else it
                            }

                        } catch (e: Exception) {
                            posts = posts.map {
                                if (it.post.id == postUI.post.id)
                                    it.copy(state = LoadState.Error(e.message ?: "Error"))
                                else it
                            }
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        loadFeed()
    }

    Column(modifier = Modifier.fillMaxSize()) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp, 30.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Social Feed", style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { loadFeed() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh")
            }
        }

        Divider()

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(8.dp, 2.dp)
        ) {
            items(posts) { postUI ->
                PostCard(postUI)
            }
        }
    }
}
@Composable
fun PostCard(postUI: PostUI) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {

        Column(modifier = Modifier.padding(12.dp)) {

            Text(postUI.post.title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(postUI.post.body)

            Spacer(modifier = Modifier.height(10.dp))

            when (val state = postUI.state) {

                is LoadState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Загрузка данных...")
                    }
                }

                is LoadState.Error -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.Red)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ошибка загрузки", color = Color.Red)
                    }
                }

                is LoadState.Ready -> {

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                color = when (state.avatar) {
                                    "COLOR_1" -> Color.Red
                                    "COLOR_2" -> Color.Blue
                                    "COLOR_3" -> Color.Green
                                    else -> Color.Gray
                                }
                            )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Комментарии:", style = MaterialTheme.typography.labelLarge)

                    state.comments.forEach {
                        Text("• ${it.name}: ${it.body}")
                    }
                }
            }
        }
    }
}
fun loadPosts(context: Context): List<SocialPost> {
    val json = context.assets.open("social_posts.json")
        .bufferedReader().use { it.readText() }

    val gson = Gson()
    val type = object : TypeToken<List<SocialPost>>() {}.type
    return gson.fromJson(json, type)
}

fun loadComments(context: Context): List<Comment> {
    val json = context.assets.open("comments.json")
        .bufferedReader().use { it.readText() }

    val gson = Gson()
    val type = object : TypeToken<List<Comment>>() {}.type
    return gson.fromJson(json, type)
}