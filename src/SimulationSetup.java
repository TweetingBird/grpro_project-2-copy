
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import itumulator.world.Location;
import itumulator.world.World;

/**
 * Indlæser en input-fil og bygger verdenen ud fra den. Filformatet er:
 *
 * <pre>
 * N
 * type antal
 * type min-max
 * ...
 * </pre>
 *
 * N er verdenens størrelse. Efter typen står enten et præcist antal eller et interval (min-max),
 * hvor et tilfældigt antal i intervallet tilføjes. Kendte typer: rabbit, grass, burrow, wolf, bear, berry,
 * carcass og "carcass fungi" (ådsel med svamp, K3-1a). Et dyr med Cordyceps skrives "cordyceps rabbit",
 * "cordyceps wolf" eller "cordyceps bear" (KF3-2a).
 * Efter antallet kan der stå et koordinat {@code (x,y)}. For bjørne er det centrum af territoriet (K2-5a);
 * uden koordinat bliver bjørnens tilfældige startplacering centrum. Store/små bogstaver og tomme linjer ignoreres.
 *
 * Indlæsningen sker i to trin, fordi størrelsen skal kendes, før World/Program kan oprettes:
 * {@link #load(Path)} / {@link #parse(List)} læser filen, og {@link #populate(World, Random)}
 * placerer elementerne tilfældigt i en verden af den rigtige størrelse.
 */
public class SimulationSetup {

    /**
     * En linje i filen: en type, et interval for antallet (min == max for et præcist antal)
     * og et valgfrit koordinat (null hvis linjen ikke har et).
     */
    public record Entry(String type, int min, int max, Location position) {
        public Entry(String type, int min, int max) {
            this(type, min, max, null);
        }
    }

    private static final Set<String> TYPES = Set.of(
            "rabbit", "grass", "burrow", "wolf", "bear", "berry", "carcass", "carcass fungi",
            "cordyceps rabbit", "cordyceps wolf", "cordyceps bear");
    /**
     * type, antal og evt. "(x,y)" - fx "bear 1 (3,5)". Typen kan bestå af to ord: "carcass fungi"
     * eller "cordyceps dyr" (et dyr med Cordyceps, fx "cordyceps wolf 1-5").
     */
    private static final Pattern LINE = Pattern.compile(
            "((?i:carcass\\s+fungi|cordyceps\\s+\\S+)|\\S+)\\s+(\\S+)(?:\\s+\\(\\s*(\\d+)\\s*,\\s*(\\d+)\\s*\\))?");

    private final int size;
    private final List<Entry> entries;

    private SimulationSetup(int size, List<Entry> entries) {
        this.size = size;
        this.entries = List.copyOf(entries);
    }

    public int getSize() {
        return size;
    }

    public List<Entry> getEntries() {
        return entries;
    }

    public static SimulationSetup load(Path file) throws IOException {
        return parse(Files.readAllLines(file, StandardCharsets.UTF_8));
    }

    /** @throws IllegalArgumentException med linjenummer, hvis filen er ugyldig. */
    public static SimulationSetup parse(List<String> lines) {
        int size = -1;
        List<Entry> entries = new ArrayList<>();
        int lineNo = 0;

        for (String raw : lines) {
            lineNo++;
            String line = raw.replace("﻿", "").trim(); // fjern evt. BOM og mellemrum
            if (line.isEmpty()) {
                continue;
            }

            if (size < 0) {
                size = parseNumber(line, lineNo);
                if (size <= 0) {
                    throw new IllegalArgumentException("Linje " + lineNo + ": størrelsen skal være positiv.");
                }
                continue;
            }

            Matcher m = LINE.matcher(line);
            if (!m.matches()) {
                throw new IllegalArgumentException("Linje " + lineNo
                        + ": forventede 'type antal', 'type min-max' evt. efterfulgt af '(x,y)', men fik '" + line + "'.");
            }
            String type = m.group(1).toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
            if (!TYPES.contains(type)) {
                throw new IllegalArgumentException("Linje " + lineNo + ": ukendt type '" + m.group(1) + "'.");
            }

            Location position = null;
            if (m.group(3) != null) {
                int x = Integer.parseInt(m.group(3));
                int y = Integer.parseInt(m.group(4));
                if (x >= size || y >= size) {
                    throw new IllegalArgumentException(
                            "Linje " + lineNo + ": koordinatet (" + x + "," + y + ") ligger uden for verdenen.");
                }
                position = new Location(x, y);
            }

            String[] range = m.group(2).split("-", -1);
            int min;
            int max;
            if (range.length == 1) {
                min = max = parseNumber(range[0], lineNo);
            } else if (range.length == 2) {
                min = parseNumber(range[0], lineNo);
                max = parseNumber(range[1], lineNo);
            } else {
                throw new IllegalArgumentException("Linje " + lineNo + ": ugyldigt antal '" + m.group(2) + "'.");
            }
            if (min > max) {
                throw new IllegalArgumentException("Linje " + lineNo + ": minimum er større end maksimum.");
            }
            entries.add(new Entry(type, min, max, position));
        }

        if (size < 0) {
            throw new IllegalArgumentException("Filen er tom: verdenens størrelse mangler på første linje.");
        }
        return new SimulationSetup(size, entries);
    }

    private static int parseNumber(String text, int lineNo) {
        try {
            int n = Integer.parseInt(text.trim());
            if (n < 0) {
                throw new IllegalArgumentException("Linje " + lineNo + ": tallet må ikke være negativt.");
            }
            return n;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Linje " + lineNo + ": '" + text + "' er ikke et helt tal.");
        }
    }

    /**
     * Placerer elementerne fra filen tilfældigt i verdenen. Blokerende elementer (kaniner) placeres på felter
     * uden blokerende element, ikke-blokerende (græs, huller) på felter uden ikke-blokerende element.
     * K2-2a: Alle ulve fra samme linje i filen kommer i samme flok. To linjer med ulve giver to flokke.
     * Har linjen et koordinat, placeres elementet dér, hvis feltet er ledigt (ellers et tilfældigt sted).
     * K2-5a: En bjørns territorium har centrum i linjens koordinat, eller i bjørnens startplacering.
     *
     * @throws IllegalStateException hvis der ikke er plads til alle elementerne.
     */
    public void populate(World world, Random r) {
        if (world.getSize() != size) {
            throw new IllegalArgumentException(
                    "Verdenen har størrelse " + world.getSize() + ", men filen kræver " + size + ".");
        }
        for (Entry e : entries) {
            int count = e.min() + r.nextInt(e.max() - e.min() + 1);
            WolfPack pack = e.type().endsWith("wolf") ? new WolfPack() : null;
            boolean nonBlocking = isNonBlocking(e.type());
            for (int i = 0; i < count; i++) {
                Location spot = freeLocation(world, nonBlocking, e.position(), e.type(), r);
                Location center = e.position() != null ? e.position() : spot;
                Object o = create(e.type(), center, r);
                if (o instanceof Wolf wolf) {
                    wolf.joinPack(pack);
                }
                world.setTile(spot, o);
            }
        }
    }

    private static boolean isNonBlocking(String type) {
        return type.equals("grass") || type.equals("burrow") || type.equals("berry");
    }

    /** center bruges kun af bjørne (centrum af territoriet). */
    private static Object create(String type, Location center, Random r) {
        if (type.startsWith("cordyceps ")) { // KF3-2a: et almindeligt dyr, der er inficeret fra start
            Animal animal = (Animal) create(type.substring("cordyceps ".length()), center, r);
            animal.infect();
            return animal;
        }
        return switch (type) {
            case "rabbit" -> new Rabbit(r.nextInt(2 * Rabbit.ADULT_AGE), r);
            case "grass" -> new Grass(r);
            case "burrow" -> new Burrow();
            case "wolf" -> new Wolf(Wolf.ADULT_AGE, r); // voksne, så flokken kan formere sig (K2-3a)
            case "bear" -> new Bear(r, center);
            case "berry" -> new BerryBush();
            case "carcass" -> new Carcass(false);
            case "carcass fungi" -> new Carcass(true);
            default -> throw new IllegalArgumentException("Ukendt type '" + type + "'.");
        };
    }

    /**
     * Et ledigt felt: det ønskede felt, hvis det er givet og ledigt, ellers et tilfældigt ledigt felt.
     * Ikke-blokerende elementer kræver et felt uden ikke-blokerende element; blokerende et felt uden blokerende.
     */
    private Location freeLocation(World world, boolean nonBlocking, Location wanted, String type, Random r) {
        if (wanted != null && isFree(world, wanted, nonBlocking)) {
            return wanted;
        }
        List<Location> candidates = new ArrayList<>();
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                Location l = new Location(x, y);
                if (isFree(world, l, nonBlocking)) {
                    candidates.add(l);
                }
            }
        }
        if (candidates.isEmpty()) {
            throw new IllegalStateException("Der er ikke plads til flere af typen '" + type + "' i verdenen.");
        }
        return candidates.get(r.nextInt(candidates.size()));
    }

    private static boolean isFree(World world, Location l, boolean nonBlocking) {
        return nonBlocking ? !world.containsNonBlocking(l) : world.isTileEmpty(l);
    }
}
