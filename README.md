# Crown Engine ItemsAdder API

A high-performance ItemsAdder wrapper for Paper plugins: custom items, font-image glyphs, and textured GUIs.

This is **not a plugin**. It is a Maven library you add as a dependency and shade into your own plugin. ItemsAdder and PlaceholderAPI stay `provided` / `softdepend` at runtime.

It exists to do one job properly: talk to ItemsAdder from a Minecraft server that has a thousand players without melting the tick.

**Requires:** Java 21, Paper 1.21.4, ItemsAdder 4.0+ (optional PlaceholderAPI).

---

## Why this library

A naive ItemsAdder wrapper does four things that fall over at scale. Each one is addressed here on purpose.

| Problem | How this library handles it |
| --- | --- |
| One BukkitRunnable per animated menu | One shared ticker per bootstrapped plugin; static menus are never visited |
| `inventory.setItem` on every slot every frame | Diffed paint — unchanged slots cost one comparison, not a packet |
| `CustomStack.getInstance` on every icon | Template cache, cloned on use, flushed on `ItemsAdderLoadDataEvent` |
| Inventory tick scans 1000 players × 41 slots every tick | Staggered player slices, skipped entirely when nothing is registered for that trigger |
| Linear scan of every `CustomItem` to match a stack | O(1) lookup by ItemsAdder namespaced id |
| `DAMAGE_TAKEN` walking the whole inventory on every hit | Main hand + armour only, unless you opt into a full scan |

---

## Installation

```xml
<dependency>
    <groupId>com.crownfall</groupId>
    <artifactId>itemsadder-api</artifactId>
    <version>1.0.0</version>
</dependency>
```

Install locally with `mvn install`, then depend on it from your plugins. ItemsAdder is compiled against `beer.devs:itemsadder-api` from Maven Central (no `maven.devs.beer` repo). Keep ItemsAdder itself as a `softdepend` at runtime.

Shade the library into your plugin JAR. **Do not shade ItemsAdder or PlaceholderAPI** — they are provided by those plugins.

```yaml
# plugin.yml
softdepend: [ItemsAdder, PlaceholderAPI]
```

---

## Bootstrap

```java
public final class MyPlugin extends JavaPlugin {
    private IAApi ia;

    @Override
    public void onEnable() {
        ia = IAApi.init(this);
        // or: IAApi.init(this, IASettings.defaults().maxOpenMenus(4000));
    }

    @Override
    public void onDisable() {
        if (ia != null) ia.shutdown();
    }
}
```

Each plugin that shades this library calls `IAApi.init` once. Listeners and the ticker live in that plugin's classloader, so copies do not fight each other.

---

## Custom items

```java
CustomItem.create("namespace:heal_staff")
    .onAction(ActionTrigger.RIGHT_CLICK, (player, item, event) -> {
        player.setHealth(Math.min(player.getHealth() + 4, 20));
    })
    .withCooldown(ActionTrigger.RIGHT_CLICK, 5_000, "<red>Wait %remaining%s")
    .onAction(ActionTrigger.INVENTORY_TICK, (player, item, event) -> {
        player.setFoodLevel(Math.min(player.getFoodLevel() + 1, 20));
    })
    .tickInterval(ActionTrigger.INVENTORY_TICK, 100)
    .register(ia.items());
```

### Consumables

```java
Consumable.create("namespace:heal_potion")
    .healAmount(6)
    .feedAmount(4)
    .potionEffect(PotionEffectType.REGENERATION, 200, 1)
    .consumeMessage("<green>Healed")
    .cooldown(3_000, "<red>Wait %remaining%s")
    .build()
    .register(ia.items());
```

### Armour sets

```java
ia.armorSets().register(ArmorSet.create("dragon")
    .helmet("namespace:dragon_helmet")
    .chestplate("namespace:dragon_chestplate")
    .leggings("namespace:dragon_leggings")
    .boots("namespace:dragon_boots")
    .setBonus(2, player -> player.addPotionEffect(
            new PotionEffect(PotionEffectType.SPEED, 40, 0, true, false)))
    .setBonus(4, player -> player.addPotionEffect(
            new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 40, 0, true, false))));
```

Bonuses are applied from the shared ticker. There is no extra scheduler per set.

### Item stacks

```java
ItemStack sword = IAItemBuilder.custom("namespace:crystal_sword")
    .name("<gradient:gold:yellow>Crystal Sword")
    .lore("<gray>Damage: <red>+50", "", "<yellow>Right-click to activate")
    .glow(true)
    .build();

ItemStack fallback = IAItemBuilder.customOrFallback("namespace:missing", Material.STONE).build();
```

---

## Menus

Every menu is one instance per viewer. Pass an ItemsAdder font-image id as the third argument for a textured background; omit it for a vanilla chest.

### Simple

```java
SimpleMenu.create(plugin, 3, "namespace:shop_gui")
    .title("<gold>Shop")
    .slot(13, icon, ctx -> ctx.getPlayer().sendMessage("Clicked"))
    .fill(pane)
    .open(player);
```

### Paginated

```java
PaginatedMenu.create(plugin, 6, "namespace:shop_gui")
    .title("<gold>Shop")
    .innerContent()
    .items(warps, warp -> MenuSlot.of(warpIcon(warp)).onClick(ctx -> teleport(ctx.getPlayer(), warp)))
    .previousButton(Slots.at(5, 3), prev)
    .nextButton(Slots.at(5, 5), next)
    .open(player);
```

Load from a database off-thread, then `supply(slots)` on the player scheduler. Page flips never re-query.

### Vertical / horizontal scroll

```java
VerticalScrollMenu.create(plugin, 6, "namespace:scroll_gui")
    .viewport(1, 4, 1, 7)
    .items(entries, this::render)
    .scrollUpButton(0, up)
    .scrollDownButton(45, down)
    .open(player);

HorizontalScrollMenu.create(plugin, 3, "namespace:hscroll_gui")
    .viewport(0, 2, 1, 7)
    .items(categories, this::render)
    .scrollUpButton(0, left)
    .scrollDownButton(8, right)
    .open(player);
```

Only the visible viewport is rendered.

### Confirm

```java
ConfirmMenu.create(plugin, 3, "namespace:confirm_gui")
    .title("<red>Are you sure?")
    .previewItem(item)
    .infoLines("<gray>Price: <green>$5,000")
    .onAccept(player -> completePurchase(player))
    .onDeny(player -> player.sendMessage("Cancelled"))
    .open(player);
```

Closing the inventory (Escape) is deny. Accept/deny look is overridable.

### Storage

```java
StorageMenu.create(plugin, 6, "namespace:storage_gui")
    .title("<gold>Storage")
    .storageSlots(Slots.inner(6))
    .itemFilter(stack -> stack.getType() != Material.BEDROCK)
    .loadContents(player -> loadFromDatabase(player))
    .onSave((player, contents) -> saveToDatabase(player, contents))
    .open(player);
```

Chrome slots stay locked. Storage slots allow place/take/swap/shift/drag.

### Animated and live-updating slots

```java
MenuSlot.updating(() -> liveBalance(player), 20L);          // every second
MenuSlot.frames(List.of(frame0, frame1, frame2), 2L);       // cycle prebuilt stacks
MenuSlot.dynamic(() -> clockIcon());                         // every menu tick

menu.animation(MenuAnimation.cycling(13, frames, 4L));
```

Frame lists are already-built `ItemStack`s. MiniMessage and ItemsAdder lookup do not run every tick.

### Slot patterns

```java
SimpleMenu.create(plugin, 4, "namespace:pattern_gui")
    .pattern(SlotPattern.create(
            "XXXXXXXXX",
            "X#######X",
            "X#######X",
            "XLXXNXXRX"))
    .patternSlot('X', pane)
    .patternSlot('#', content)
    .patternSlot('L', prev, ctx -> previous())
    .open(player);
```

Subclass any menu type and override `decorate` / `populate` when the fluent API is not enough.

---

## Glyphs

```java
ia.glyphs().register("coin", "namespace:coin_icon", "currency");

IAGlyph coin = ia.glyphs().require("coin");
player.sendMessage(TextUtil.parse(player, "Balance: <coin> 500", coin.asTagResolver("coin")));

Component hud = GlyphBuilder.create()
    .append(IAGlyph.require("namespace:hud_bg"))
    .shift(-200)
    .append(coin, 10)
    .appendText("<white>500")
    .buildComponent(player);

GlyphProgressBar.create()
    .filled(IAGlyph.require("namespace:bar_filled"))
    .empty(IAGlyph.require("namespace:bar_empty"))
    .segments(10)
    .render(0.75f);
```

If PlaceholderAPI is present, `%ia_glyph_coin%` and `%ia_glyph_heart_-3%` resolve automatically.

---

## Settings

```java
IAApi.init(this, IASettings.defaults()
    .animationIntervalTicks(2)
    .clickCooldownMillis(120)
    .maxOpenMenus(2000)
    .itemTickPlayersPerTick(50)          // 1000 players fully scanned once per second
    .damageTakenScansFullInventory(false));
```

`ia.stats()` returns `open= clicks= throttled= items= glyphs=` for diagnostics.

---

## Shading

Relocate this library if several plugins on the same server shade it under different package names. Do **not** relocate `dev.lone.itemsadder` or `me.clip.placeholderapi`.

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-shade-plugin</artifactId>
    <version>3.5.3</version>
    <executions>
        <execution>
            <phase>package</phase>
            <goals><goal>shade</goal></goals>
            <configuration>
                <relocations>
                    <relocation>
                        <pattern>com.crownfall.ia</pattern>
                        <shadedPattern>your.plugin.lib.ia</shadedPattern>
                    </relocation>
                </relocations>
            </configuration>
        </execution>
    </executions>
</plugin>
```

---

## Building from source

```
mvn -q test
mvn -q install
```

---

## Layout

```
com.crownfall.ia
  IAApi, IASettings
  item/           CustomItem, ItemRegistry, IAItemBuilder, actions, consumables, armour
  menu/           IAMenu, types (simple, paged, scroll, storage, confirm), slots, animation
  glyph/          IAGlyph, registry, builder, progress bar, PlaceholderAPI expansion
  layout/         Slots, Pagination, Viewport, TickInterval, SlotMask
  schedule/       Folia-aware MenuScheduler
  util/           TextUtil, IAUtil
```
