package com.example

import com.example.data.model.AppThemeId
import com.example.data.model.DebtItem
import com.example.data.model.DebtStatus
import com.example.data.model.DebtType
import com.example.data.model.DompetkuRoute
import com.example.data.model.GoldPurity
import com.example.data.model.SplitMode
import com.example.data.model.TrashKind
import com.example.util.Formatters
import com.example.util.PinCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun formatRp_formatsIndonesianCurrency() {
    assertEquals("Rp6.500.000", Formatters.formatRp(6_500_000.0))
    assertEquals("-Rp250.000", Formatters.formatRp(-250_000.0))
    assertEquals("Rp0", Formatters.formatRp(0.0))
  }

  @Test
  fun monthsBack_returnsRequestedCountInOrder() {
    val months = Formatters.monthsBack(6)
    assertEquals(6, months.size)
    assertTrue(months.zipWithNext().all { (a, b) -> a < b })
  }

  @Test
  fun pinCrypto_encryptsAndVerifiesCorrectly() {
    val secret = PinCrypto.createPin("123456")
    assertNotEquals("123456", secret.hashHex)
    assertTrue(PinCrypto.verifyPin("123456", secret.saltHex, secret.hashHex))
    assertFalse(PinCrypto.verifyPin("654321", secret.saltHex, secret.hashHex))
  }

  @Test
  fun allEightThemesAreConfigured() {
    assertEquals(8, AppThemeId.entries.size)
    assertEquals(AppThemeId.PASTEL, AppThemeId.fromKey("unknown"))
    assertEquals(1.0, GoldPurity.K24.factor, 0.0001)
  }

  @Test
  fun debtItem_calculatesStatusAndRemainingCorrectly() {
    val unpaid = DebtItem(
      id = "d1",
      type = DebtType.UTANG,
      personName = "Budi",
      title = "Pinjaman",
      totalAmount = 500_000.0,
      paidAmount = 0.0,
    )
    assertEquals(DebtStatus.BELUM_LUNAS, unpaid.status)
    assertEquals(500_000.0, unpaid.remainingAmount, 0.01)

    val partial = unpaid.copy(paidAmount = 200_000.0)
    assertEquals(DebtStatus.CICILAN, partial.status)
    assertEquals(300_000.0, partial.remainingAmount, 0.01)

    val paid = unpaid.copy(paidAmount = 500_000.0)
    assertEquals(DebtStatus.LUNAS, paid.status)
    assertEquals(0.0, paid.remainingAmount, 0.01)
  }

  @Test
  fun splitModeAndPhase2RoutesExist() {
    assertEquals(SplitMode.BY_ITEM, SplitMode.fromKey("item"))
    assertEquals(SplitMode.EQUAL, SplitMode.fromKey("unknown"))
    assertTrue(DompetkuRoute.entries.containsAll(listOf(DompetkuRoute.DEBTS, DompetkuRoute.BILLS, DompetkuRoute.SPLIT_BILL)))
    assertTrue(TrashKind.entries.containsAll(listOf(TrashKind.DEBT, TrashKind.BILL, TrashKind.SPLIT)))
  }
}
