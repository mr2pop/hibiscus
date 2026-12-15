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

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Liefert zu haeufigen Rueckmeldecodes der Bank einen kurzen Hinweis zur Behebung
 * und optional einen Link auf den passenden Abschnitt im Wiki.
 * Da die Banken manche Codes fuer verschiedene Ursachen verwenden, kann ein Hinweis
 * zusaetzlich an ein Stichwort im Text der Rueckmeldung gebunden sein. Passt bei
 * so einem Code kein Stichwort, wird bewusst kein Hinweis geliefert.
 * Die Texte sind die deutschen Original-Texte und werden erst beim Anzeigen per
 * i18n.tr() uebersetzt. Framework-unabhaengig gehalten (keine Jameica-Laufzeitabhaengigkeit),
 * damit die Zuordnung isoliert unit-testbar bleibt.
 *
 * @since 2.13.0
 */
public class BankReturnCodeHints
{
  private final static String WIKI = "https://www.willuhn.de/wiki/doku.php?id=";

  /**
   * Erkennt einen 4-stelligen Rueckmeldecode, dem ein ":" oder " -" folgt.
   * Beispiele: "9391:Unbekannte Kundensystem-ID", "9942 - PIN ungueltig".
   */
  private final static Pattern CODE = Pattern.compile("(?<![0-9])([0-9]{4})(?=\\s*[:\\-])");

  private final static List<Hint> HINTS;

  static
  {
    List<Hint> l = new ArrayList<Hint>();
    // Reihenfolge: je Code zuerst die Eintraege mit Stichwort, dann der Eintrag ohne Stichwort.
    add(l,"9391",null,"Die Bank kennt die gespeicherte Kundensystem-ID nicht mehr. Öffnen Sie den Bank-Zugang und klicken Sie auf \"Synchronisieren\".",
        WIKI + "support:faq#bpd_aktualisieren_synchronisieren");
    add(l,"9076",null,"Die Bank verlangt einen Abgleich des Empfängernamens (VoP). Öffnen Sie den Bank-Zugang und klicken Sie einmalig auf \"Synchronisieren\".",
        WIKI + "vop#die_vop-pruefung_funktioniert_auch_in_hibiscus_2120_nicht");
    add(l,"9942","neue\\s+pin\\s+zu\\s+(kurz|lang)","Die neue PIN entspricht nicht der von der Bank vorgegebenen Länge. Bitte wählen Sie eine PIN mit der zulässigen Anzahl an Zeichen.",
        null);
    add(l,"9942",null,"Die Bank meldet eine ungültige PIN. Bitte prüfen Sie die PIN. Bei einem neuen Zugang muss die Start-PIN meist zuerst im Online-Banking der Bank geändert werden.",
        null);
    add(l,"9931",null,"Der Zugang oder das Konto ist bei der Bank gesperrt. Die Sperre kann in der Regel nur im Online-Banking oder von der Bank aufgehoben werden.",
        null);
    add(l,"9075",null,"Die Bank verlangt eine starke Kundenauthentifizierung (TAN). Die eigentliche Ursache steht meist in einer Meldung davor. Hilft das nicht, setzen Sie das TAN-Verfahren zurück und synchronisieren Sie den Bank-Zugang.",
        WIKI + "support:list:tan-verfahren#tan-verfahren_wechseln");
    add(l,"9078",null,"Die Bank erkennt das Banking-Programm nicht als registriert. Ursache ist meist eine veraltete Version. Aktualisieren Sie Hibiscus und synchronisieren Sie anschließend den Bank-Zugang.",
        WIKI + "support:faq#bpd_aktualisieren_synchronisieren");
    add(l,"9010","umfangreich|zu\\s+gro(ß|ss)","Die Anfrage ist für die Bank zu umfangreich. Rufen Sie zum Beispiel einen kürzeren Zeitraum ab.",
        null);
    add(l,"9010","nicht\\s+verfügbar|nicht\\s+verfuegbar|(zurzeit|derzeit)\\s+nicht","Das System der Bank ist vorübergehend nicht verfügbar. Bitte versuchen Sie es später erneut.",
        null);
    add(l,"9210","buchungstag|ausführungstermin|ausfuehrungstermin","Bitte prüfen Sie das Ausführungsdatum des Auftrages. Es ist zum Beispiel kein Bankarbeitstag oder die Frist bis zur Ausführung ist überschritten.",
        null);
    add(l,"9210","tan\\s+inkonsistent","Die Bank hat den Auftrag wegen einer nicht passenden TAN verworfen. Bitte erfassen Sie ihn neu und geben Sie ihn mit einer neuen TAN frei.",
        null);
    HINTS = Collections.unmodifiableList(l);
  }

  private static void add(List<Hint> l, String code, String keyword, String text, String url)
  {
    Pattern p = keyword != null ? Pattern.compile(keyword,Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE) : null;
    l.add(new Hint(code,p,text,url));
  }

  /**
   * Sucht in der Meldung nach einem bekannten Rueckmeldecode.
   * Je Code wird nur der Text bis zum naechsten Code betrachtet.
   * @param message die Meldung, wie sie von der Bank bzw. HBCI4Java kommt.
   * @return der Hinweis zum ersten bekannten Code oder NULL, wenn keiner gefunden wurde.
   */
  public static Hint find(String message)
  {
    if (message == null || message.length() == 0)
      return null;

    // Erst alle Fundstellen sammeln, damit wir je Code den zugehoerigen Text kennen
    List<int[]> found = new ArrayList<int[]>();
    Matcher matcher = CODE.matcher(message);
    while (matcher.find())
      found.add(new int[]{matcher.start(1),matcher.end(1)});

    for (int i=0;i<found.size();++i)
    {
      String code = message.substring(found.get(i)[0],found.get(i)[1]);
      int end = (i+1 < found.size()) ? found.get(i+1)[0] : message.length();
      String text = message.substring(found.get(i)[1],end);

      // Code bekannt, aber kein Stichwort passt: kein Hinweis fuer diesen Code - lieber keiner als ein falscher
      Hint fallback = null;
      for (Hint h:HINTS)
      {
        if (!h.code.equals(code))
          continue;
        if (h.keyword == null)
        {
          if (fallback == null)
            fallback = h;
        }
        else if (h.keyword.matcher(text).find())
        {
          return h;
        }
      }
      if (fallback != null)
        return fallback;
    }
    return null;
  }

  /**
   * Liefert die Liste aller bekannten Hinweise.
   * @return Liste aller bekannten Hinweise.
   */
  public static Map<String,Hint> getAll()
  {
    Map<String,Hint> m = new LinkedHashMap<String,Hint>();
    for (int i=0;i<HINTS.size();++i)
      m.put(HINTS.get(i).code + "#" + i,HINTS.get(i));
    return Collections.unmodifiableMap(m);
  }

  /**
   * Ein Hinweis zu einem Rueckmeldecode.
   */
  public static class Hint
  {
    private final String code;
    private final Pattern keyword;
    private final String text;
    private final String url;

    private Hint(String code, Pattern keyword, String text, String url)
    {
      this.code    = code;
      this.keyword = keyword;
      this.text    = text;
      this.url     = url;
    }

    /**
     * @return der Rueckmeldecode.
     */
    public String getCode()
    {
      return this.code;
    }

    /**
     * @return der deutsche Hinweis-Text. Muss beim Anzeigen per i18n.tr() uebersetzt werden.
     */
    public String getText()
    {
      return this.text;
    }

    /**
     * @return optionaler Link auf den passenden Wiki-Abschnitt oder NULL.
     */
    public String getUrl()
    {
      return this.url;
    }
  }
}
