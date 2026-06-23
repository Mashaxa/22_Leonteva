package com.example.a22_leonteva

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Collections

// 1. Модель данных для одной карточки
data class CardItem(
    val id: Int,
    val imageResId: Int,
    var isFlipped: Boolean = false,
    var isMatched: Boolean = false
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MemoryGame()
        }
    }
}

@Composable
fun MemoryGame() {
    // 2. Хранение состояния игры (Список карточек, переменные)
    var cards by remember { mutableStateOf(generateShuffledCards()) }
    var firstSelectedIndex by remember { mutableStateOf<Int?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Основной экран
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Кнопка перезапуска
        Button(onClick = {
            cards = generateShuffledCards()
            firstSelectedIndex = null
            isProcessing = false
        }) {
            Text("Начать заново")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. Игровое поле 6x6
        LazyVerticalGrid(
            columns = GridCells.Fixed(6),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(cards) { card ->
                CardItemView(
                    card = card,
                    onClick = {
                        // Логика клика по карточке
                        if (!isProcessing && !card.isFlipped && !card.isMatched) {
                            val index = cards.indexOf(card)
                            if (index != -1) {
                                cards = cards.mapIndexed { i, c ->
                                    if (i == index) c.copy(isFlipped = true) else c
                                }.toMutableList()

                                if (firstSelectedIndex == null) {
                                    firstSelectedIndex = index
                                } else {
                                    // У нас есть две открытые карточки
                                    isProcessing = true
                                    scope.launch {
                                        checkMatch(cards, firstSelectedIndex!!, index) { updatedCards ->
                                            cards = updatedCards
                                            firstSelectedIndex = null
                                            isProcessing = false
                                        }
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}

// 4. Компонент отрисовки одной карточки
@Composable
fun CardItemView(card: CardItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .aspectRatio(1f)
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (card.isMatched) Color.Transparent else Color(0xFF6200EE)
        ),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (card.isFlipped || card.isMatched) {
                // Если карточка открыта или совпала, показываем вашу картинку
                Image(
                    painter = painterResource(id = card.imageResId),
                    contentDescription = "Картинка",
                    modifier = Modifier.size(48.dp) // Размер картинки в ячейке
                )
            } else {
                // Если закрыта - показываем рубашку
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_background),
                    contentDescription = "Рубашка",
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}

// 5. Логика проверки совпадений и перезапуска
fun generateShuffledCards(): MutableList<CardItem> {
    // Список ID ваших картинок. Мы берем первые 18 из папки drawable
    val images = listOf(
        R.drawable.img1, R.drawable.img2, R.drawable.img3, R.drawable.img4, R.drawable.img5, R.drawable.img6,
        R.drawable.img7, R.drawable.img8, R.drawable.img9, R.drawable.img10, R.drawable.img11, R.drawable.img12,
        R.drawable.img13, R.drawable.img14, R.drawable.img15, R.drawable.img16, R.drawable.img17, R.drawable.img18
    )

    val list = mutableListOf<CardItem>()
    // Создаем пары
    images.shuffled().take(18).forEachIndexed { index, resId ->
        list.add(CardItem(index * 2, resId))
        list.add(CardItem(index * 2 + 1, resId))
    }

    // Перемешиваем
    Collections.shuffle(list)
    return list
}

// 6. Асинхронная проверка на совпадение
suspend fun checkMatch(
    cards: List<CardItem>,
    firstIndex: Int,
    secondIndex: Int,
    onUpdated: (MutableList<CardItem>) -> Unit
) {
    // Ждем немного, чтобы игрок увидел вторую открытую карту (задержка 500мс)
    delay(500)

    val updatedCards = cards.toMutableList()
    val firstCard = updatedCards[firstIndex]
    val secondCard = updatedCards[secondIndex]

    if (firstCard.id == secondCard.id) {
        // Карточки совпали - помечаем их как удаленные (isMatched)
        updatedCards[firstIndex] = firstCard.copy(isMatched = true, isFlipped = true)
        updatedCards[secondIndex] = secondCard.copy(isMatched = true, isFlipped = true)
    } else {
        // Не совпали - переворачиваем обратно
        updatedCards[firstIndex] = firstCard.copy(isFlipped = false)
        updatedCards[secondIndex] = secondCard.copy(isFlipped = false)
    }
    onUpdated(updatedCards)
}