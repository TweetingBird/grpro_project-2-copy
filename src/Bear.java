import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import itumulator.executable.DisplayInformation;
import itumulator.world.Location;
import itumulator.world.World;

/** En bjørn med et territorium (K2-5a). Den jager og spiser bær. */
public class Bear extends Animal {

private static final int MAX_ENERGY = 200;
// radius (i antal skridt) omkring territoriecentrum. (de holder sig inden for).
private static final int TERRITORY_RADIUS = 5;
// Hvor meget kød bjørnen højst spiser af et ådsel pr. trin.
public static final int BITE_SIZE = 60;
// Energi bjørnen tager fra en ulv pr. slag.
public static final int WOLF_DAMAGE = 40;
// sandsynligheden for at bjørnen tager et skridt udenfor sit territorium.
private static final double LEAVE_TERRITORY_CHANCE = 0.05;

private final Location territoryCenter;

// opretter en bjørn med et givet territoriecentrum.
public Bear(Random r, Location territoryCenter) {
    super(0, r);
    this.territoryCenter = territoryCenter;
}

// simulation for bjørnen.
@Override 
protected void behave(World world) {
    IncrementAge();
    consumeEnergy(1);
    if (energy < 1) {
        energy = 1; // en bjørn sulter ikke ihjel; kun en flok ulve kan dræbe den (KF2-4)
    }

    Location here = world.getLocation(this);
    
    // Spiser bær på nuværende felt, hvis bjørnen er sulten og busken har modne bær (K2-6a).
    if (energy < maxEnergy() && world.getNonBlocking(here) instanceof BerryBush bush && bush.hasBerries()) {
            energy = Math.min(maxEnergy(), energy + bush.harvestBerries());
            return;
        }

    // angriber og spiser et dyr på nabofelt(k2-4b).
    if (energy < maxEnergy() && huntAdjacent(world, here)) {
        return;
    }
    // holder sig inden for territoriet (sjældent udenfor - k2-5a):
    if (!isWithinTerritory(here) && r.nextDouble() >= LEAVE_TERRITORY_CHANCE) {
        stepToward(world, here, territoryCenter);
        return;
    }
    // søger efter nærmeste byttedyr I territoriet.
    if (energy < maxEnergy()) {
        Location foodTarget = findNearestFoodInTerritory(world, here);
        if (foodTarget != null) {
            stepToward(world, here, foodTarget);
            return;
        }
    }
    // vandrer randomly rund inden for territoriet.
    wanderInTerritory(world, here);
}
// Spiser først et ådsel på et nabofelt; ellers dræbes et dyr, som bliver til et ådsel.
private boolean huntAdjacent(World world, Location here) {
    Carcass carcass = adjacentCarcass(world, here);
    if (carcass != null) {
        eatCarcass(world, carcass, BITE_SIZE);
        return true;
    }
    List<Animal> prey = new ArrayList<>();

    for (Location location : world.getSurroundingTiles(here)) {
        Object tileObj = world.getTile(location);
        if (tileObj instanceof Animal animal && animal != this) {
            prey.add(animal);
        }
    }

    if (prey.isEmpty()) {
        return false;
    }

    Animal target = prey.get(r.nextInt(prey.size()));
    if (target instanceof Wolf wolf) {
        // En ulv er et farligt bytte (Tema 2: bjørne og ulve kæmper): et slag svækker den, men dræber den ikke altid.
        wolf.consumeEnergy(WOLF_DAMAGE);
        if (wolf.getEnergy() <= 0) {
            wolf.die(world);
        }
    } else {
        target.die(world);
    }
    return true;
}

/** KF2-4: Bjørnen rammes af en ulv og kan dø. */
public void hitByWolf(World world, int damage) {
    consumeEnergy(damage);
    if (energy <= 0 && world.isOnTile(this)) {
        die(world);
    }
}

@Override
public int meatAmount() {
    return 150;
}

// Finder nærmeste dyr, ådsel eller bærbusk med modne bær i territoriet.
private Location findNearestFoodInTerritory(World world, Location here) {
    Location bestTarget = null;
    int bestDistance = Integer.MAX_VALUE;

    for (Map.Entry<Object, Location> entry : world.getEntities().entrySet()) {
        Object entity = entry.getKey();
        Location location = entry.getValue();

        if (location == null || !isWithinTerritory(location)) {
            continue;
        }
        boolean isFood = (entity instanceof Animal animal && animal != this)
                || entity instanceof Carcass
                || (entity instanceof BerryBush bush && bush.hasBerries());

        if (isFood) {
            int distanceToFood = distance(here, location);
            if (distanceToFood < bestDistance) {
                bestDistance = distanceToFood;
                bestTarget = location;
            }
        }
    }

    return bestTarget;
}

// For bjørnen til at gå til et tilfældigt ledigt nabofelt indenfor territoriet.
private void wanderInTerritory(World world, Location here) {
    List<Location> free = new ArrayList<>(world.getEmptySurroundingTiles(here));
    if (free.isEmpty()) {
        return;
    }
    List<Location> inside = new ArrayList<>();
    for (Location l : free) {
        if (isWithinTerritory(l)) {
            inside.add(l);
        }
    }
    List<Location> choices = inside.isEmpty() ? free : inside;
    world.move(this,choices.get(r.nextInt(choices.size())));
}
// tjekker om en placering ligger indenfor bjørnens territorium(K2-5a).

public boolean isWithinTerritory(Location loc) {
        return distance(loc, territoryCenter) <= TERRITORY_RADIUS;
    }

public Location getTerritoryCenter() {
        return territoryCenter;
    }

public int maxEnergy() {
        return MAX_ENERGY;
    }


public DisplayInformation getInformation() {
        return lookIfInfected(new DisplayInformation(Color.darkGray, "bear"));
    }
}

