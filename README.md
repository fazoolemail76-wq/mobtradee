# Mob Trading (Fabric, Minecraft 26.1.2)

Craft the **Mob Trading Wand**, right-click one of 20 mobs, and trade with it.

> **STATUS: UNVERIFIED SOURCE.** This project was written without network access, so it has
> **never been compiled or run**. Expect a small number of compile errors caused by 26.1.2 API
> differences (see "Likely fix points"). No JAR is included; build it yourself.

## Crafting

```
E   E = Ender Pearl
B   B = Blaze Rod
S   S = Stick
```
(vertical column, shaped recipe `mobtrading:mob_trading_wand`)

## Using the wand
- Right-click a living mob with the wand in **either hand**. It never attacks, never damages, has no durability, and blocks the mob's normal interaction (no milking, riding, etc.).
- Unsupported mobs: "This mob has no trades!". Dead mobs never open a screen.
- Click an offer, then **Trade** (or double-click an offer). Unaffordable offers are dimmed with a red arrow; limited offers show remaining stock.

## Trades (all 20 mobs x 2 = 40)
See `src/main/java/com/mobtrading/trade/Trades.java`. Mobs: cow, pig, sheep, chicken, rabbit, horse, bee, wolf,
enderman, piglin, creeper, zombie, skeleton, spider, slime, witch, blaze, ghast, phantom, drowned.
Notes: "Flowers" = any of the 12 small vanilla flowers (mixed allowed); "Wool -> Matching Carpet" needs 2 wool of the
same colour; sheep wool reward is a random colour.

## Building
Requires **Java 25**.
1. Check current versions at https://fabricmc.net/develop/ and edit `gradle.properties`
   (`loader_version`, `loom_version`, `fabric_api_version` are best guesses).
2. Generate the wrapper (the binary `gradle-wrapper.jar` is not included):
   `gradle wrapper --gradle-version 9.4.1` (or copy the wrapper from the Fabric example mod).
3. `./gradlew build` -> JAR in `build/libs/mob-trading-1.0.0.jar`.
4. Drop it in `mods/` with Fabric Loader and Fabric API (server and client both need it).

## Configuration (`config/mobtrading.json`, auto-generated)
- `enabledMobs` - per-mob on/off (all true by default)
- `limitedStockEnabled`, `stockRefreshTicks` (default 24000), `stockLimits` ("mob:index" -> per-player stock, 0 = unlimited)
- `soundEnabled`, `particlesEnabled`
- `priceMultiplier` and `mobPriceMultipliers` (payment counts, minimum 1)
Limited by default (per player per refresh): rabbit foot 8, saddle 4, crying obsidian 6, TNT 16, emerald 8, bow 8,
slime block 16, swiftness potion 10, magma cream (blaze) 16, ghast gold 8, ghast pearl 4, slow falling 6, nautilus shell 4.
Stock is held in memory and resets on server restart.

## Security model
The client only sends "trade #N" or "closed". The server checks an open session, entity alive, distance <= 8 blocks,
mob enabled, index range, 3-tick cooldown, stock, and payment; it edits a **copy** of the inventory and commits only if both
payment and reward fit, so payment is never taken without the reward. Packets run on the server thread, so trades are serialised.

## Likely fix points (unverified guesses for 26.1.2)
| File | Guess | If it fails |
|---|---|---|
| `client/Draw.java` | `GuiGraphicsExtractor` with `fill/text/item/itemDecorations/setTooltipForNextFrame` | rename to the real GuiGraphics methods; this is the only GUI-draw file |
| `client/TradeScreen.java` | `extractRenderState(...)`, `mouseClicked(MouseButtonEvent, boolean)`, `removed()` | match `Screen`'s real method names |
| `MobTradingMod.java` | `PayloadTypeRegistry.playS2C()/playC2S()` | may be `clientboundPlay()/serverboundPlay()` |
| `MobTradingMod.java` | `UseEntityCallback` on the client returning SUCCESS suppresses vanilla interaction | verify wand never triggers normal interaction |
| `ModItems.java` | `Item.Properties().setId(...)`, `ItemLore`, `ENCHANTMENT_GLINT_OVERRIDE` | adjust to current item API |
| `Trades.java` | `PotionContents.createItemStack(Item, Holder<Potion>)`, `Potions.SWIFTNESS/SLOW_FALLING`, `Items.NAUTILUS_SHELL` | adjust names |
| `build.gradle` | `net.fabricmc.fabric-loom`, `splitEnvironmentSourceSets()` | follow the Fabric example mod |

The mob icon in the GUI is the mob's spawn egg item (no custom pixel art needed); panels, slots, arrow and button are drawn in code in vanilla style, so there are no GUI texture files to go missing.
