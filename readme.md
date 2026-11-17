# WorldSimulator (nogle komponenter hedder stadig ITUmulator)

*Alle filer i dette repository er maskinoversat fra originalen og kan derfor indeholde fejl (oprindeligt på dansk). Desuden er størstedelen af formateringen gået tabt på grund af GitHubs markdown-format.*

Hvis du er lærer og vil bruge projektet helt eller delvist, så se markdown-filen [her](./teachers/readme.md).
Bibliotekets kildekode findes [her](./src/), og dokumentationen findes online [her](https://sebastiannicolajsen.github.io/WorldSimulator/) eller som filer [her](./documentation/). Projektbeskrivelsen og de tilhørende temaer, som de blev gennemført første gang, findes [her](./project/).


# Introduktionsguide

Denne fil er en introduktion til at bruge biblioteket, hvor du bygger en lille minisimulation. Før du går i gang, er det en god idé at gøre dig bekendt med den tilhørende Java-dokumentation, som findes [her](https://sebastiannicolajsen.github.io/WorldSimulator/). Vi bruger biblioteket af flere grunde. Først og fremmest, så du kan øve dig i at bruge (og forstå) biblioteker, du ikke har brugt før.

<p align="center">
    <img src="./images/gif.gif"/>
</p>


Eksemplet ovenfor viser først to kaniner og en ulv. Eksempelkoden er beskrevet [her](./documentation/gif-example.md).

## Indholdsfortegnelse
- [Bibliotekets struktur](#bibliotekets-struktur)
- [World](#world)
- [Simulator](#simulator)
- [Executable](#executable)
- [Display](#display)
- [Kom godt i gang](#kom-godt-i-gang)
- [Eksempler](#eksempel-tilfældig-placering-af-personer-og-tilhørende-tests)
- [Test af vores Person](#test-af-vores-person)
- Detaljeret forklaring: Actor-interfacet og metoden act *(afsnittet findes ikke i denne kopi)*
- Rækkefølgen af kald til act *(findes ikke i denne kopi)*
- Brug af getSurroundingTiles og den nuværende placering *(findes ikke i denne kopi)*
- Flere handlinger i metoden act *(findes ikke i denne kopi)*
- Brug af DynamicDisplayProvider *(findes ikke i denne kopi)*

## Bibliotekets struktur
ITUmulator består af fire pakker: display, executable, simulator og World. Du kommer ikke til at bruge alle fire (primært **World**), men tilsammen gør de det muligt at køre vores simulation. Herunder er en kort introduktion til deres formål. Se i øvrigt Java-dokumentationen for detaljer.

### World
*World* er den pakke, vi arbejder mest med i projektet. Når vi opretter en **World** (ud fra en given størrelse), får vi en verden bestående af et todimensionelt "kort" og ekstra information om verdenen, fx om det er nat eller dag. Det er illustreret i figur 1. **World** arbejder med klassen *Location*, som er en abstraktion over et koordinatsæt. Med de to ting kan forskellige aktører (fx dyr, planter og græs) tilføjes til kortet og verdenen. Det er illustreret i figur 2. Selvom en **World** er todimensionel, kan vi faktisk have såkaldte ikke-blokerende elementer (altså elementer, som andre objekter kan stå oven på). Det er illustreret i figur 3, hvor det ikke-blokerende element kunne være græs. Man kan ikke stable flere ikke-blokerende elementer oven på hinanden. Alt, hvad vi placerer på kortet, er normalt blokerende og fylder dermed et helt felt.

Til sidst er det værd at nævne, at der i **World** er stor forskel på at *fjerne* (remove) noget og at *slette* (delete) det. At fjerne noget betyder blot, at det ikke længere er på kortet (altså vist i verdenen), men det eksisterer stadig i den. Det er vist i figur 4. Det betyder, at aktører, der ikke er slettet, stadig handler i verdenen, når simulationen kører. Det kan udnyttes, hvis et dyr gemmer sig i en hule og på et tidspunkt beslutter sig for at springe ud. At slette noget betyder, at det forsvinder både fra kortet og fra verdenen (objektet ophører med at eksistere), som illustreret i figur 5.

### Simulator
Simulator-pakken styrer og kører vores simulation (og opdaterer brugerfladen efter behov). Du får for det meste ikke brug for denne pakke. Det er dog vigtigt at forstå **Actor**-interfacet i den. For at systemet kan simulere de objekter, vi tilføjer (altså lade dem handle), skal de implementere **Actor**-interfacet. Interfacet består af én metode, `act`, der tager en **World** som parameter. Vi ser nærmere på interfacet i kom-godt-i-gang-guiden.

### Executable
Executable-pakken indeholder tre abstraktioner, der skal gøre det nemmere at bruge systemet som helhed. Guiden introducerer disse klasser. Hvis du vil ændre et objekts udseende dynamisk under simulationen (hvilket guiden ikke viser), skal du se på klassen **DynamicDisplayInformationProvider**.

### Display
Display-pakken tager sig af alt det grafiske. Vi går heller ikke i dybden med den, da vi kan styre det, vi har brug for, gennem executable-pakken (Program).

## Kom godt i gang
Kom-godt-i-gang-guiden hjælper dig i gang med at bruge biblioteket. Det anbefales, at alle i din gruppe prøver at følge den selv. I selve projektet skal I indlæse fra filer, men det har I set flere gange før, så guiden fokuserer ikke på det. I stedet handler den om at tilføje en "menneske"-aktør, der går tilfældigt rundt i vores verden, indtil det bliver nat, hvor personen blot går hen og "dør". Bevægelsen er illustreret i den følgende serie af billeder. Til sidst beskriver vi kort, hvordan man begynder at teste sådanne personer.

**Bemærk, at der undervejs i guiden er anbefalede opgaver, som du skal løse.**

Første skridt er at oprette et nyt program sådan her:

```java
int size = 3; // størrelsen på vores "kort" (altid kvadratisk)
int delay = 1000; // forsinkelse mellem hvert simulationstrin (i ms)
int display_size = 800; // skærmopløsning (i px)
Program p = new Program(size, display_size, delay); // opret et nyt program
World world = p.getWorld(); // hent verdenen, hvor vi skal tilføje ting!
```

Hvor præcis du skriver denne kode, er op til dig. Du bør dog løbende overveje (under udviklingen), om den skal ændres! Det er vigtigt, at du husker at importere de rigtige klasser fra både **Executable**- og **World**-pakkerne.

Dernæst kan vi oprette vores **Person**. Opret derfor en ny klasse med det navn, og sørg for, at den implementerer **Actor**-interfacet fra **Simulator**-pakken:

```java
public class Person implements Actor {
    @Override
    public void act(World world) {
        System.out.println("I ain't doin’ nothin’!");
    }
}
```

Som du kan se, gør denne klasse ikke andet end at printe "I ain't doin’ nothin’!", når metoden kaldes.

Nu kan vi gå tilbage til der, hvor vi oprettede vores program, og tilføje en **person** (husk igen at importere de relevante klasser):

```java
Person person = new Person();
Location place = new Location(0, 1);
world.setTile(place, person);
```

Før vi kører simulationen, vil vi bestemme, hvordan vores **Person** ser ud. Der er flere muligheder, og vi anbefaler, at du undersøger klassen **DisplayInformation** og interfacet **DynamicDisplayInformationProvider**, som kan bruges på forskellige måder til at styre, hvordan objekter vises. Du kan se afsnit 4, hvis du vil have mere information.

Hvis vi fx vil have, at vores personer er røde, kan vi registrere det sådan i programmet:

```java
DisplayInformation di = new DisplayInformation(Color.red);
p.setDisplayInformation(Person.class, di);
```

Her bruger vi standardbiblioteket **awt** til at lave en farve. Farver kan naturligvis også angives på andre måder (søg efter *awt.Color*). **DisplayInformation** understøtter desuden blandt andet billeder. Den første parameter til metoden *setDisplayInformation* kan virke uklar. Den skal bare vise, at denne visuelle indstilling gælder for alle instanser af klassen **Person**.

Ud over billeder kan vi også opdatere billeder dynamisk, mens programmet kører. Her skal du se på **DynamicDisplayInformationProvider**, hvis det interesserer dig.

Derefter skal vi bare vise vores simulation og køre den:

```java
p.show(); // viser simulationen
for (int i = 0; i < 200; i++) {
    p.simulate(); // kører 200 runder; 'act' kaldes 200 gange for alle placerede aktører
}
```

Nu vil du bemærke, at "I ain't doin’ nothin’!" bliver printet to hundrede gange. Det er ikke rigtig det, vi vil have. Derfor kan vi gå tilbage til klassen **Person** og implementere egentlig logik i metoden *act*. Her kunne man skrive:

```java
Set<Location> freeLocations = world.getSurroundingTiles(this);
```

Vi er ikke interesserede i felter, hvor der allerede står noget (det bliver relevant senere). Vi vil blot tage det første ledige felt og flytte derhen ved at kalde `move` med den nye placering.

Bemærk, at når vi ikke fortæller **World** noget om den nuværende placering, men bruger *this* som parameter, henviser vi til det aktuelle objekt, som skal flyttes (læs om de forskellige metoder i klassen **World**, da der er mange nyttige). Grunden til, at vi omdanner mængden til en liste, er, at vi så kan hente et element fra den.

Når du har overskrevet metoden `act` med metoden ovenfor og kører simulationen igen, vil du se, at vores person bevæger sig rundt på kortet. Det er dog endnu ikke helt tilfældigt, og personerne dør heller ikke, når natten falder på.

Dine opgaver er derfor nu:
- Brug **World**s `delete`-metode til at fjerne personer, når natten falder på.
- Sørg for, at det sted, personerne flytter hen næste gang, er helt tilfældigt. Her kan klassen **Random** fra standardbiblioteket give tilfældige tal.
- Hvad sker der, når der ikke er nogen ledige felter? Opfører dit program sig som forventet? Test det ved at implementere en JUnit-test.

For at løse de tre opgaver bør du læse mere om klassen **World**. Vi anbefaler, at du læser den tilhørende Java-dokumentation og gør dig bekendt med de forskellige muligheder, klassen giver. Det er afgørende at forstå dem for at komme videre.

Desuden giver et senere afsnit (*Actor-interfacet og metoden act*) dig bedre indsigt i, hvad der sker, og hvorfor det virker.

Herunder gennemgår vi nogle andre opgaver sammen. Du bør have løst de tre opgaver, før du fortsætter.

## Eksempel: tilfældig placering af personer og tilhørende tests

**Du skal nu placere 10 personer tilfældigt på kortet.** Du bør også overveje, hvad du skal gøre, hvis der allerede er noget på det sted.

Herunder viser vi én måde at gøre det på, men du bør have prøvet selv først.

Der er flere måder at placere 10 personer tilfældigt i verdenen (vi tænker specifikt på to måder. Kan du forklare begge?). Koden skal stå lige der, hvor vi opretter simulationen, faktisk lige før kaldet af *show*-metoden.

Versionen, vi skriver herunder, vælger tilfældige placeringer, indtil vi har placeret 10 personer:

```java
int amount = 10;
Random r = new Random();
for(int i = 0; i < amount; i++){
    // Mere kode kommer her senere.
}
```

Vi angiver, hvor mange vi vil tilføje (som variabel), og opretter en ny instans af klassen **Random**, fordi vi i hvert gennemløb af løkken gør følgende: tilføjer på et tilfældigt sted (tilfældige x- og y-koordinater):

```java
int amount = 10;
Random r = new Random();
for(int i = 0; i < amount; i++){
    int x = r.nextInt(size);
    int y = r.nextInt(size);
    Location l = new Location(x,y);
    w.setTile(l, new Person());
}
```

Så langt så godt! Vi får dog et problem, når vi prøver at køre programmet, fordi vi måske forsøger at tilføje en person, hvor der allerede er en! I så fald kaster **World** en exception, da det ikke er tilladt.

Derfor skal vi tjekke, om der er plads på det tiltænkte sted, før vi tilføjer en person. Hvis der ikke er, prøver vi nye tilfældige koordinater, indtil vi finder et ledigt felt:

```java
for(int i = 0; i < amount; i++){
    int x = r.nextInt(size);
    int y = r.nextInt(size);
    Location l = new Location(x,y);
    
    // Så længe feltet ikke er tomt, prøver vi et nyt tilfældigt sted:
    while(!w.isTileEmpty(l)) {
        x = r.nextInt(size);
        y = r.nextInt(size);
        l = new Location(x,y);
    }
    
    // Og så kan vi bruge det:
    world.setTile(l, new Person());
}
```

[Bonusspørgsmål: Hvad ville der ske, hvis vi "glemte" at øge size fra 3, mens amount stadig var sat til 10?]

### Test af vores Person

Her sætter vi en simpel test op, der vurderer, om en person bevæger sig korrekt, når `act` kaldes (når det er dag). Opgaven indebærer også at sætte en lille verden op, så vi kan se, om personen handler korrekt.

Når man står over for mere komplekse krav, der skal testes, kan man forestille sig, at man har brug for flere forskellige verdener (til forskellige tests). Indtil videre sætter vi den op i vores BeforeEach-metode.

Der er mange måder at teste på. Det anbefales at læse mere om de typer assertions, man kan lave med JUnit.

Herunder er nogle eksempler med AAA-teknikken (*Arrange*, *Act*, *Assert*):

```java
public class PersonTest {
    World w;

    @BeforeEach
    public void setUp() {
        w = new World(2); // Vi opretter blot en verden af størrelse 2 for enkelhedens skyld.
    }

    ... // selve testen kommer her; man bør også have en AfterEach-metode, som er udeladt for enkelhedens skyld.
}
```

Nu er vi klar til vores egentlige test! Navngiv dem, så det er tydeligt, hvad de vurderer:

```java
@Test
public void personMovesDuringDay(){
    Person p = new Person(); // Personen, vi bruger til testen.
    Location l = new Location(0,0); // Placeringen, vi bruger.
    
    w.setDay(); // Sørg for, at det er dag, da det er vores testcase.
    w.setCurrentLocation(l); // Lad som om, vi er nået til dette objekt.
    w.setTile(l,p); // Placer personen på placeringen l.
    
    p.act(w); // Kør 'act'-metoden.
    
    // Nu laver vi vores tjek; der er flere muligheder:
    
    Location n = w.getLocation(p); // Vi skal bruge placeringen...
    
    assertNull(w.getTile(l)); // Vi forventer, at personen har flyttet sig...
    assertNotNull(n); // Så vi sikrer, at den nye placering findes.
    assertNotEquals(l,n); // Og at den gamle og nye placering ikke er ens.
}
```

Denne test tjekker på flere måder, om personen har flyttet sig korrekt! Ideelt set bør du lave lignende tests for alle krav, du har implementeret for Person.

På grund af andre krav, du har implementeret, er det muligt, at testen ovenfor ikke holder i dit program. Kan du forstå hvorfor?

Bemærk, at testeksemplet ovenfor bruger `setCurrentLocation`. Hvis du er i tvivl om hvorfor, så læs afsnit 4!

Det er utroligt nyttigt at lave sådanne tests jævnligt, da de lader os vurdere, om de enkelte aktører opfører sig som forventet under bestemte omstændigheder. Det kan blive svært (eller umuligt) at vurdere adfærden uden dem.
