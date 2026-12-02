# Battle Arena

Battle Arena är ett turbaserat Java-spel där spelaren väljer en karaktär och möter en datorstyrd motståndare. Spelaren och datorn turas om att attackera eller använda en särskild förmåga. Matchen pågår tills en karaktär når 0 HP, och programmets delar samarbetar för att visa matchen och spara resultatet i en historik.

## Karaktärer och regler

| Karaktär | Max-HP | Vanlig attack | Specialförmåga |
|---|---:|---:|---|
| **Warrior** | 120 | Slumpmässigt 5–15 skada | **Defend:** halverar skadan från nästa inkommande attack. Heltalsskada avrundas nedåt. |
| **Mage** | 90 | Slumpmässigt 8–18 skada | **Heal:** försöker återställa 15 HP, men HP går aldrig över max-HP. |
| **Ranger** | 105 | Slumpmässigt 6–16 skada | **Precise Shot:** gör slumpmässigt 12–20 skada. |

På sin tur väljer varje karaktär en handling: `ATTACK` eller `SPECIAL`. Specialförmågan kan användas en gång per match. Datorns karaktär och handling väljs slumpmässigt. HP kan inte gå under 0. Efter varje handling visas vad som hände och båda karaktärernas HP. Matchen avslutas när någon når 0 HP, och vinnaren visas.

## Kommunikationsdiagram

Diagrammet visar programmets faktiska anrop: `Main` väljer datorns karaktär och startar `Game`. `Game` kör matchen och returnerar `GameResult` till `Main`. Först därefter använder `Main` `Client` för att skicka resultatet till `Server`. Vid historikvisning frågar `Main` Client, som i sin tur frågar Server.

![Kommunikationsdiagram för Battle Arena](docs/communication-diagram.svg)

Heldragna pilar visar anrop/förfrågningar i pilens riktning. Streckade pilar visar svar tillbaka. Resultatet går från `Game` till `Main` innan det skickas vidare till Client och Server.

## Klassdiagram

Diagrammet visar klassernas ansvar och centrala relationer. En vanlig pil går från klassen som använder/anropar till klassen den använder. Därför går pilarna från `Game` till `Character` och `ComputerPlayer`. Metodernas returvärden visas i metodsignaturerna; de är inte extra anropspilar. `Client` kodar och avkodar resultat med `ResultStore`. En öppen triangel pekar mot basklassen och visar arv. En streckad linje med öppen triangel pekar mot interfacet som implementeras.

![Klassdiagram med färgkodade klasser och tydliga relationer](docs/class-diagram.svg)

## Matchens steg

Sekvensdiagrammet visar vem som skickar information till vem, i tidsordning. Läs uppifrån och ned.

![Sekvensdiagram över en match i Battle Arena](docs/match-sequence.svg)

## Programflöde steg för steg

1. **Spelaren anger namn och val.** `Main` sköter menyn och läser in namnet samt spelarens karaktär. Menykoden hålls i `Main` så att den inte blandas ihop med spelreglerna.
2. **Matchen startar.** `Main` ber `Game` starta matchen. `Game` ansvarar för turordning och regler, så matchens logik går att testa utan att testa menyer och utskrifter.
3. **Karaktärerna deltar.** `Game` arbetar mot den gemensamma basklassen `Character`. `Warrior`, `Mage` och `Ranger` delar grundläggande egenskaper men kan ha olika förmågor. Arv och polymorfism gör att `Game` kan hantera karaktärerna gemensamt utan att ta bort deras skillnader.
4. **Datorn väljs och agerar.** Innan matchen skapas ber `Main` ett `ComputerPlayer`-objekt slumpa fram datorns karaktär. Under matchen frågar `Game` ett annat `ComputerPlayer`-objekt vilken handling datorn ska göra.
5. **Spelarna turas om.** `ActionType` representerar handlingarna, exempelvis `ATTACK` och `SPECIAL`. Efter varje handling visas vad som hände och bådas återstående HP. HP-reglerna ser till att värdet aldrig blir mindre än 0.
6. **Matchen avslutas.** `Game` upptäcker när någon når 0 HP, avgör vinnaren, skapar ett `GameResult` och returnerar det till `Main`.
7. **Resultatet skickas och sparas.** `Main` ger resultatet till `Client`, som skickar det till `Server`. Servern hanterar klientanslutningen i en separat `Thread` och använder `ResultStore` för att lägga till resultatet i en fil med `Path` och `Files`, utan att skriva över äldre matcher.
8. **Historiken visas.** När spelaren väljer historik ber `Main` klienten om den. `Client` frågar servern; servern läser filen och skickar historiken tillbaka för visning.
9. **Kvaliteten kontrolleras.** De nuvarande JUnit-testerna kontrollerar karaktärsregler och att Client/Server kan spara och läsa flera resultat. För redovisning av TDD visar gruppen sitt faktiska RED → GREEN → REFACTOR-förlopp; att testerna passerar nu bevisar inte i sig hur de skrevs.

## Viktiga designval

- **Objektorientering:** En gemensam basklass samlar karaktärernas gemensamma data och beteenden. Arv och polymorfism gör att karaktärerna kan fungera olika utan att matchen behöver känna till alla detaljer.
- **Interface:** `SpecialAbility` beskriver ett faktiskt beteende som karaktärerna tillhandahåller.
- **Enum:** `ActionType` håller reda på möjliga handlingar, till exempel `ATTACK` och `SPECIAL`.
- **Ansvar:** `Main` sköter meny och inmatning. Spellogiken ligger i `Game` och modellklasser, inte i `Main`.
- **Tester:** Det finns sex tester i `CharacterTest` och ett integrationstest i `ClientServerTest`. De kontrollerar attackskada, HP-gräns, läkning, Warrior-försvar, Ranger-specialattack, karaktärernas max-HP och att flera resultat kan sparas och hämtas via Client/Server. Det finns ännu inget separat test som spelar en hel match och kontrollerar vinnaren.
- **Client/Server:** Klienten skickar matchresultat, inte själva spelet. Servern lyssnar på loopback-adressen (samma dator) och hanterar varje klientanslutning i en separat tråd. `ResultStore` sparar/läser historik med `Path` och `Files`. En ny match läggs till utan att äldre resultat försvinner.
- **Felhantering:** Felaktig inmatning och problem med anslutning eller filer ska hanteras så att programmet visar ett begripligt fel i stället för att krascha direkt.

## Client/Server – fördjupning

- **Hur fungerar kommunikationen?** Efter en match returnerar `Game` ett `GameResult` till `Main`. `Main` anropar `Client`, som skickar kodad resultattext till `Server`. Servern tar emot begäran i en egen klienttråd, avkodar resultatet, anropar `ResultStore` och sparar det. När spelaren ber om historik läser Server samma fil och skickar tillbaka tidigare resultat.
- **Varför sparar Server?** Servern blir den gemensamma ägaren av historikfilen. Då går klientens ansvar att begränsa till att skicka och visa data, medan servern samlar skrivning och läsning på ett ställe. Det minskar risken att flera klienter hanterar historiken på olika sätt.
- **Varför en separat tråd?** Servern har en tråd som väntar på nya anslutningar och startar en separat tråd för varje ansluten Client. Då kan servertråden fortsätta vänta på nästa anslutning medan en klient hanteras. `ResultStore` synkroniserar filens läsning och skrivning på samma objekt.
- **Vad krävs för två mänskliga spelare över nätverk?** Datorns slumpval ersätts av en andra klient. Båda klienterna behöver ansluta till servern, skicka sina val och få uppdateringar om matchens tillstånd. Protokollet behöver hantera turordning, anslutningsavbrott och ogiltiga eller för sena handlingar.
- **Hur ändras ansvarsfördelningen?** Klienterna ansvarar för användargränssnitt och för att skicka spelarens val. Servern hanterar spelare, sessioner, turordning och resultat. Servern bör vara den auktoritativa platsen för spelreglerna, så att en klient inte själv kan bestämma skada eller vinnare.
- **Var bör HP, skada och vinnare beräknas?** I en nätverksversion bör servern beräkna HP, skada, turordning och vinnare. Om varje klient själv avgör dessa värden kan klienterna få olika resultat eller skicka manipulerade värden. Klienterna kan visa tillståndet, men servern validerar handlingar och skickar ut det godkända resultatet.
- **Vilka problem uppstår när flera spelar samtidigt?** Servern behöver skilja matchernas tillstånd åt, hantera flera trådar och undvika att samtidiga skrivningar skadar historikfilen. Den behöver även hantera frånkopplingar, långsamma klienter, ogiltiga meddelanden och begränsningar för resurser. En mer avancerad version kan använda en databas och köer eller synkronisering för delad data.

## Kvalitet och vidareutveckling

Projektet prioriterar tydligt ansvar mellan klasser, testbar spellogik och tillförlitlig hantering av matchhistorik. En möjlig vidareutveckling är att låta två spelare mötas över nätverket, med servern som ansvarig för matchtillstånd och validering av handlingar.

## Kom igång

**Krav:** Java 17 och Maven. Öppna projektet i IntelliJ IDEA som ett Maven-projekt. Starta `org.example.Main` från IntelliJ, eller bygg och kör testerna från projektets rotmapp:

```bash
mvn test
```

Spelet visar en terminalmeny för att starta en match, visa historiken eller avsluta. Servern kör lokalt på samma dator. Standardfilen för historik är `data/match-history.txt`.
