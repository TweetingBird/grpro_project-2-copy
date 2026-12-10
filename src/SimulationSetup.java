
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
 * Læser en input-fil og bygger verdenen.
 * Første linje er størrelsen. Derefter "type antal" eller "type min-max".
 * Et koordinat (x,y) kan tilføjes.
 */
public class SimulationSetup {

    /** En linje i input-filen. */
    public record Entry(String type, int min, int max, Location position) {
        public Entry(String type, int min, int max) {
            this(type, min, max, null);
        }
    }

    private static final Set<String> TYPES = Set.of(
            "rabbit", "grass", "burrow", "wolf", "bear", "berry", "carcass", "carcass fungi",
            "cordyceps rabbit", "cordyceps wolf", "cordyceps bear");
    /** Mønster for en linje, fx "bear 1 (3,5)". */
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

    /** @throws IllegalArgumentException hvis filen er ugyldig */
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
     * Placerer elementerne i verdenen.
     * Ulve fra samme linje får samme flok (K2-2a).
     * Et koordinat styrer bjørnens territorium (K2-5a).
     * @throws IllegalStateException hvis der ikke er plads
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

    /** center bruges kun til bjørne. */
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

    /** Det ønskede felt, ellers et tilfældigt ledigt felt. */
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
