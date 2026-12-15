/**********************************************************************
 *
 * Copyright (c) 2026 Olaf Willuhn
 * All rights reserved.
 *
 * This software is copyrighted work licensed under the terms of the
 * Jameica License.  Please consult the file "LICENSE" for details.
 *
 **********************************************************************/

package de.willuhn.jameica.hbci.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet die Auswertung des Meldungstextes in "BankReturnCodeHints".
 */
final class TestBankReturnCodeHintsText
{
  /**
   * 9010 liefert je nach Text unterschiedliche Hinweise - oder keinen.
   */
  @Test
  void test9010()
  {
    BankReturnCodeHints.Hint big   = BankReturnCodeHints.find("9010:Verarbeitung nicht möglich - Benutzernachricht zu umfangreich");
    BankReturnCodeHints.Hint later = BankReturnCodeHints.find("9010:Verarbeitung nicht möglich, Verarbeitungssystem nicht verfügbar");
    BankReturnCodeHints.Hint later2 = BankReturnCodeHints.find("9010 - Auftrag zurzeit nicht möglich");
    assertEquals("9010",big.getCode());
    assertEquals("9010",later.getCode());
    assertTrue(big.getText().contains("umfangreich"));
    assertTrue(later.getText().contains("vorübergehend"));
    assertEquals(later.getText(),later2.getText());
    assertNotEquals(big.getText(),later.getText());

    // Ohne passendes Stichwort: kein Hinweis
    assertNull(BankReturnCodeHints.find("9010:Verarbeitung nicht möglich"));
    assertNull(BankReturnCodeHints.find("9010:TAN-Index-Anfrage schlug fehl"));
  }

  /**
   * 9210 nur mit eindeutigem Stichwort.
   */
  @Test
  void test9210()
  {
    assertTrue(BankReturnCodeHints.find("9210:Inhaltlich ungültig - Datum ist kein Buchungstag").getText().contains("Ausführungsdatum"));
    assertTrue(BankReturnCodeHints.find("9210:Mindestzeitraum bis zum Ausführungstermin überschritten").getText().contains("Ausführungsdatum"));
    assertTrue(BankReturnCodeHints.find("9210:Auftrag abgelehnt - Zwei-Schritt-TAN inkonsistent. Eingereichter Auftrag gelöscht").getText().contains("TAN"));
    assertNull(BankReturnCodeHints.find("9210:Inhaltlich ungültig"));
    assertNull(BankReturnCodeHints.find("9210:Keine gültige Kontoverbindung."));
  }

  /**
   * 9942: neue PIN mit falscher Laenge vs. ungueltige PIN.
   */
  @Test
  void test9942()
  {
    String len = BankReturnCodeHints.find("9942:Neue PIN zu kurz").getText();
    assertEquals(len,BankReturnCodeHints.find("9942:neue PIN zu lang").getText());
    String pin = BankReturnCodeHints.find("9942:PIN ungültig").getText();
    assertNotEquals(len,pin);
    assertEquals(pin,BankReturnCodeHints.find("9942:neue PIN ungültig").getText());
  }

  /**
   * Der Text eines Codes darf nicht in den naechsten Code hineinwirken.
   */
  @Test
  void testTextPerCode()
  {
    // Das Stichwort "Buchungstag" gehoert zu 9800, nicht zu 9210 -> kein Hinweis fuer 9210, 9800 hat keinen
    assertNull(BankReturnCodeHints.find("9210:Inhaltlich ungültig, 9800:Abgebrochen kein Buchungstag"));
    // Ein spaeterer bekannter Code wird weiterhin gefunden, auch wenn ein frueherer ohne passendes Stichwort war
    assertEquals("9391",BankReturnCodeHints.find("9210:Inhaltlich ungültig, 9391:Neue Kundensystem-ID holen").getCode());
    assertEquals("9391",BankReturnCodeHints.find("9800:Dialog abgebrochen, 9391:Neue Kundensystem-ID holen").getCode());
  }
}
