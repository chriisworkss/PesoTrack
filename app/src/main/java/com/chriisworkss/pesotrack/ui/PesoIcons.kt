package com.chriisworkss.pesotrack.ui

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.chriisworkss.pesotrack.R
import com.chriisworkss.pesotrack.data.*

enum class PesoIcon(@get:DrawableRes val resource: Int) {
    Home(R.drawable.pt_home),
    Ledger(R.drawable.pt_ledger),
    Budget(R.drawable.pt_budget),
    Chart(R.drawable.pt_chart),
    More(R.drawable.pt_more),
    Plus(R.drawable.pt_plus),
    Income(R.drawable.pt_income),
    Expense(R.drawable.pt_expense),
    Transfer(R.drawable.pt_transfer),
    Wallet(R.drawable.pt_wallet),
    Cash(R.drawable.pt_cash),
    Phone(R.drawable.pt_phone),
    Bank(R.drawable.pt_bank),
    Goal(R.drawable.pt_goal),
    Food(R.drawable.pt_food),
    Basket(R.drawable.pt_basket),
    Transit(R.drawable.pt_transit),
    Power(R.drawable.pt_power),
    Shop(R.drawable.pt_shop),
    Health(R.drawable.pt_health),
    Book(R.drawable.pt_book),
    Play(R.drawable.pt_play),
    HomeCost(R.drawable.pt_home_cost),
    Repeat(R.drawable.pt_repeat),
    Family(R.drawable.pt_family),
    Tag(R.drawable.pt_tag),
    Work(R.drawable.pt_work),
    Gift(R.drawable.pt_gift),
    Receipt(R.drawable.pt_receipt),
    Calendar(R.drawable.pt_calendar),
    Settings(R.drawable.pt_settings),
    Search(R.drawable.pt_search),
    Filter(R.drawable.pt_filter),
    Next(R.drawable.pt_next),
    Back(R.drawable.pt_back),
    Close(R.drawable.pt_close),
    Eye(R.drawable.pt_eye),
    EyeOff(R.drawable.pt_eye_off),
    Check(R.drawable.pt_check),
    Shield(R.drawable.pt_shield)
}

@Composable fun PIcon(icon: PesoIcon, label: String? = null, modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current) = Icon(painterResource(icon.resource), label, modifier, tint)

fun Kind.icon() = when (this) {
    Kind.Income -> PesoIcon.Income
    Kind.Expense -> PesoIcon.Expense
    Kind.Transfer -> PesoIcon.Transfer
}

private val expenseIcons = listOf(PesoIcon.Food, PesoIcon.Basket, PesoIcon.Transit, PesoIcon.Power,
    PesoIcon.Phone, PesoIcon.Shop, PesoIcon.Health, PesoIcon.Book, PesoIcon.Play, PesoIcon.HomeCost,
    PesoIcon.Repeat, PesoIcon.Family, PesoIcon.Tag)
private val incomeIcons = listOf(PesoIcon.Work, PesoIcon.Cash, PesoIcon.Ledger, PesoIcon.Bank, PesoIcon.Gift, PesoIcon.Income)

fun Category.icon(): PesoIcon = when {
    kind == Kind.Expense && id.startsWith("expense-") && mark == Mark.Diamond ->
        expenseIcons.getOrNull(id.substringAfter('-').toIntOrNull() ?: -1)
    kind == Kind.Income && id.startsWith("income-") && mark == Mark.Diamond ->
        incomeIcons.getOrNull(id.substringAfter('-').toIntOrNull() ?: -1)
    else -> null
} ?: mark.icon()

fun Wallet.icon() = if (mark == Mark.Circle) type.icon() else mark.icon()
fun WalletType.icon() = when (this) {
    WalletType.Cash -> PesoIcon.Cash
    WalletType.GCash, WalletType.Maya -> PesoIcon.Phone
    WalletType.Bank -> PesoIcon.Bank
    WalletType.Savings -> PesoIcon.Goal
    WalletType.Other -> PesoIcon.Wallet
}
fun Mark.icon() = when (this) {
    Mark.Circle -> PesoIcon.Tag
    Mark.Diamond -> PesoIcon.Ledger
    Mark.Square -> PesoIcon.Wallet
    Mark.Star -> PesoIcon.Goal
}
fun Mark.iconLabel(typeIcon: Boolean = false) = when (this) {
    Mark.Circle -> if (typeIcon) "Wallet type icon" else "Label"
    Mark.Diamond -> "Ledger"
    Mark.Square -> "Wallet"
    Mark.Star -> "Goal"
}
