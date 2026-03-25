# Shop Expansion: Typed Purchaseables, Inline Category Rotations, And Category/Offer Currency Support

## Summary

Expand the shop with three connected changes:

1. Explicit purchaseable types for offers:
   - `single_item`
   - `bundle`

2. Category-defined time rotations:
   - rotation config lives directly inside each category JSON
   - no separate rotation files
   - a rotating category shows a rolling window of visible offers
   - one offer advances per rotation step

3. Currency abstraction for the shop:
   - category defines default currency
   - offer may override currency
   - support bank spur and item-based currency

This plan also adopts your schema simplifications:

- offer JSON keeps canonical root fields:
  - `type`
  - `category`
  - `display_name`
  - `price`
  - `reward`
- remove `sort_order` from offers
- remove `enabled` from offers
- sorting is defined per category
- category rotation is inline, not in separate files

## Locked Semantics

These are the implementation decisions for the updated design:

- A rotating category owns:
  - rotation duration
  - how many offers are visible at once
- The category’s offers are ordered by category-level sorting rules.
- At runtime, the category shows a rolling contiguous window of offers from that ordered list.
- The window advances by one offer each rotation step.
- If `visible_count = 3`, rotation behaves like:
  - step 0: offers `0,1,2`
  - step 1: offers `1,2,3`
  - step 2: offers `2,3,4`
  - wrapping cyclically
- “one offer should rotate at a time” is implemented as exactly one-offer window advancement per step.

## Canonical JSON Schemas

## Shop Offer JSON

### Single-item offer

```json
{
  "type": "single_item",
  "category": "incore:basic_supplies",
  "display_name": "Field Rations",
  "price": 18,
  "reward": {
    "stack": "minecraft:bread",
    "count": 8
  }
}
```

### Bundle offer

```json
{
  "type": "bundle",
  "category": "incore:basic_supplies",
  "display_name": "Field Pack",
  "price": 75,
  "reward": [
    { "stack": "minecraft:bread", "count": 8 },
    { "stack": "minecraft:torch", "count": 16 }
  ]
}
```

### Optional offer addition

Offers may optionally override category currency:

```json
{
  "type": "single_item",
  "category": "incore:chartered_rotation",
  "display_name": "Refined Diamond",
  "price": 4,
  "currency": {
    "type": "incore:item",
    "item": "minecraft:emerald"
  },
  "reward": {
    "stack": "minecraft:diamond",
    "count": 1
  }
}
```

### Notes

- `sort_order` is removed from offers.
- `enabled` is removed from offers.
- offer ordering comes entirely from category sorting rules plus rotation state

## Shop Category JSON

Extend category JSON with:

- default currency
- sorting mode
- optional inline rotation config

### Non-rotating category example

```json
{
  "display_name": "Basic Supplies",
  "tab": "supplies",
  "sort_order": 10,
  "enabled": true,
  "stock_mode": "category_bucket",
  "initial_stock": 30,
  "replenish_mode": "none",
  "currency": {
    "type": "incore:bank_spur"
  },
  "offer_sort": "id"
}
```

### Rotating category example

```json
{
  "display_name": "Chartered Rotation",
  "tab": "rotations",
  "sort_order": 30,
  "enabled": true,
  "stock_mode": "per_item",
  "initial_stock": 8,
  "replenish_mode": "shop_rotation",
  "currency": {
    "type": "incore:item",
    "item": "minecraft:emerald"
  },
  "offer_sort": "rotation_time_remaining",
  "rotation": {
    "duration_hours": 24,
    "visible_count": 1
  }
}
```

## Category sorting rules

Add category-level offer sorting with these options:

- `id`
- `rotation_time_remaining`

### `id`

- sort visible offers by offer id ascending string order

### `rotation_time_remaining`

This is only valid for rotating categories.

Semantics:
- visible offers are ordered by urgency of leaving the visible window
- the currently oldest visible offer, which will rotate out next, appears first
- then the next one after it, and so on

For a rolling window, this means visible offers are shown in the same order as the current window sequence starting from the current head.

Example:
- full ordered category offers: `A B C D E`
- `visible_count = 3`
- current step window: `C D E`
- visible sort by `rotation_time_remaining` renders:
  - `C` first, because it leaves next step
  - `D` second
  - `E` third

For non-rotating categories:
- `rotation_time_remaining` is invalid and category load should fail validation

## Rotation Model

## Inline rotation config

Add a category rotation definition object inside category JSON:

- `duration_hours`
- `visible_count`

No separate rotation file or entry list exists.

### Rotation visibility algorithm

For a rotating category:

1. get the category’s ordered full offer list
2. compute current step:
   - `step = floor(now / durationMillis)`
3. compute rolling window start:
   - `start = step mod offerCount`
4. visible window contains `visible_count` offers from that start, wrapping cyclically
5. the next step advances start by exactly one offer

### Validation rules

For a rotating category:

- `duration_hours >= 1`
- `visible_count >= 1`
- category must have at least one offer
- if `visible_count > offerCount`, clamp visible count to offer count at runtime or validate/load as invalid
- recommended default: clamp to offer count at runtime and log once

### Replenishment integration

Add new replenish mode:

- `shop_rotation`

Semantics:
- stock reset token changes whenever the category’s rotation step changes

Token shape:
- `shop:<category_id>#<step>`

This keeps rotation visibility and rotation-based stock refresh aligned.

## Currency Model

## Category default + offer override

Currency precedence:

1. if offer has `currency`, use it
2. else use category currency

### Initial supported currency types

- `incore:bank_spur`
- `incore:item`

### `bank_spur`

- uses Numismatics bank balance
- `price` is spur amount

### `item`

```json
{
  "type": "incore:item",
  "item": "minecraft:emerald"
}
```

- `price` is item count
- available balance is player inventory count of that item
- purchase consumes matching items from player inventory
- initial implementation matches by item type only, not components

## Java Type Model

## Purchaseable types

Add:

- `sealed interface ShopPurchaseableDefinition permits ShopSingleItemPurchaseableDefinition, ShopBundlePurchaseableDefinition`
- `ShopSingleItemPurchaseableDefinition`
  - `String stackSpec`
  - `int count`
- `ShopBundlePurchaseableDefinition`
  - `List<ShopRewardStackDefinition> items`
- `ShopRewardStackDefinition`
  - `String stackSpec`
  - `int count`

Refactor `ShopOfferDefinition` to:

- `ResourceLocation id`
- `ResourceLocation categoryId`
- `String displayName`
- `int price`
- `@Nullable ShopCurrencySpec currencyOverride`
- `ShopPurchaseableDefinition purchaseable`

Offer definition no longer contains:

- `sortOrder`
- `enabled`

## Category types

Refactor `ShopCategoryDefinition` to include:

- `ShopCurrencySpec defaultCurrency`
- `ShopOfferSortMode offerSortMode`
- `@Nullable ShopCategoryRotationDefinition rotation`

Add:

- `ShopCategoryRotationDefinition`
  - `int durationHours`
  - `int visibleCount`

Add:

- `ShopOfferSortMode`
  - `ID`
  - `ROTATION_TIME_REMAINING`

## Currency types

Add:

- `ShopCurrencyType`
- `ShopCurrencySpec`
- `ShopCurrencyView`
- `ShopCurrencyRegistry`
- `BankSpurShopCurrencyType`
- `ItemShopCurrencyType`

## Service / Runtime Changes

## Building visible offers

Refactor `ShopService.buildScreenData(...)`:

1. build all category views
2. for each category:
   - get all offers in that category
   - sort full category list by canonical base order:
     - offer id ascending
   - if rotating:
     - derive visible rolling window from category rotation config
     - sort visible window according to category `offer_sort`
   - if non-rotating:
     - sort full visible list according to category `offer_sort`
       - currently only `id` is valid here
3. flatten visible offers into `ScreenData`

Important:
- offers that are outside the current rotation window are not included in `ScreenData`
- they are not merely marked unavailable; they are absent

## Selection fallback

When rotation changes and current offer disappears:

- keep category selected if category still exists
- select first visible offer in category
- if no visible offers remain, selected offer becomes empty
- purchase workspace closes if selected offer disappears

## Purchase flow

Refactor `ShopService.purchase(...)`:

1. resolve offer/category
2. verify the offer is currently visible in its category
3. clamp quantity `1..64`
4. resolve effective currency
5. check affordability with currency type
6. resolve granted stacks from purchaseable type
7. validate inventory fit across all granted stacks
8. consume currency
9. consume stock by quantity
10. give stacks
11. dirty data and fire purchase event

### Shared grant normalization

Even with separate purchaseable types, grant execution should normalize to `List<ItemStack>`.

Add helpers:

- `resolveGrantedStacks(...)`
- `canFitAll(...)`
- `giveOrDropAll(...)`

## Parsing And Validation

## Offer parsing

`ShopOfferDefinition.fromJson(...)` parses:

- required:
  - `type`
  - `category`
  - `display_name`
  - `price`
  - `reward`
- optional:
  - `currency`

Validation:

- `type == single_item` requires `reward` object
- `type == bundle` requires `reward` array
- `price >= 1`
- reward stack counts `>= 1`
- reward stack specs valid
- if currency override exists, it must parse

## Category parsing

`ShopCategoryDefinition.fromJson(...)` parses:

- existing category fields
- required `currency`
- required `offer_sort`
- optional `rotation`

Validation:

- category currency must parse
- if `rotation` exists:
  - `duration_hours >= 1`
  - `visible_count >= 1`
- if `replenish_mode == shop_rotation`, `rotation` must exist
- if `offer_sort == rotation_time_remaining`, `rotation` must exist
- if no `rotation`, only `id` is valid as `offer_sort`

## Offer manager validation

`ShopOfferManager` should validate against categories:

- category exists
- offer parses
- if category has no rotation:
  - offer needs no extra rotation metadata
- no enable flag filtering anymore
- base ordering is by category then offer id

## Screen/View Model Changes

## CategoryView

Extend `ShopService.CategoryView` with:

- `CurrencyView currency`
- `boolean rotating`
- `long rotationRemainingMillis`
- `int visibleOfferCount`

Recommended final fields:

- `String categoryId`
- `String displayName`
- `String tabId`
- `int sortOrder`
- `String stockMode`
- `String replenishMode`
- `int availableStock`
- `boolean locked`
- `CurrencyView currency`
- `boolean rotating`
- `long rotationRemainingMillis`
- `int visibleOfferCount`

## OfferView

Refactor `ShopService.OfferView` to include:

- `String offerId`
- `String categoryId`
- `String displayName`
- `int price`
- `String type`
- `PurchaseableView reward`
- `CurrencyView currency`
- `String previewStackSpec`
- `int availableStock`
- `boolean locked`
- `long rotationRemainingMillis`

For rotating categories, `rotationRemainingMillis` for an offer means:
- time until that visible offer leaves the rolling window

For non-rotating categories:
- `-1`

This field powers category sort mode `rotation_time_remaining` and optional UI labels.

## UI Changes

## Header / funds panel

Make the active category/shop funds panel currency-aware:

- bank spur category: show bank balance
- item currency category: show inventory item count and icon

If selected offer overrides currency:
- purchase workspace must show the offer’s effective currency
- header may continue showing category default balance, but the workspace must be authoritative

## Offer cards

Cards should show:

- price amount
- currency label/icon
- reward summary based on type
- optional remaining-time hint for rotating offers when useful

## Purchase workspace

Purchase workspace should show:

- effective currency balance
- price each in effective currency
- total cost in effective currency
- reward details:
  - single-item: one reward row
  - bundle: full contents list

## Rotating category cues

For rotating categories:

- show remaining time until next rotation on the category workspace
- if `offer_sort == rotation_time_remaining`, visible offers should visually read as “leaves next” ordering

## Data Migration

## Existing offer JSONs

Convert all current first-party shop offer JSON files to:

- `type`
- `category`
- `display_name`
- `price`
- `reward`

Since current first-party offers are single-item, convert them to `single_item`.

Example:

```json
{
  "type": "single_item",
  "category": "incore:basic_supplies",
  "display_name": "Torch Bundle",
  "price": 24,
  "reward": {
    "stack": "minecraft:torch",
    "count": 32
  }
}
```

## Existing category JSONs

Convert first-party category JSONs to include:

- `currency`
- `offer_sort`
- optional inline `rotation`

Recommended initial mapping:

- `basic_supplies`
  - currency: `bank_spur`
  - offer_sort: `id`
- `daily_exchange`
  - currency: `bank_spur`
  - offer_sort: `id`
  - can remain non-rotating even if it has daily stock reset
- `chartered_rotation`
  - currency: `item` using `minecraft:emerald`
  - offer_sort: `rotation_time_remaining`
  - inline rotation:
    - `duration_hours: 24`
    - `visible_count: 1`
  - `replenish_mode: shop_rotation`
- `expedition_cache`
  - currency: `bank_spur`
  - offer_sort: `id`

## Testing

## Parsing tests

Add tests for:

- category parses required currency
- category parses `offer_sort`
- category parses inline rotation
- invalid `rotation_time_remaining` on non-rotating category rejected
- canonical single-item offer parses
- canonical bundle offer parses
- invalid offer type rejected
- invalid reward shape rejected

## Rotation tests

Add tests for:

- rolling window with `visible_count = 1`
- rolling window with `visible_count > 1`
- wraparound at end of offer list
- visible ordering by `rotation_time_remaining`
- replenish token changes when rotation step changes
- offer selection fallback when rotation advances

## Currency tests

Add tests for:

- bank spur category purchase
- item currency category purchase
- offer currency override wins over category default
- insufficient item currency rejects purchase
- category view and offer view currency payloads are populated correctly

## Purchaseable tests

Add tests for:

- single-item rewards grant correctly
- bundle rewards grant correctly
- quantity multiplication
- inventory fit across multiple stacks

## Manual scenarios

- migrated existing offers render and purchase correctly
- rotating category with `visible_count = 1` shows exactly one offer at a time
- rotating category with larger visible count shows rolling window behavior
- offers in a rotating category reorder by time remaining
- item-currency category shows correct balance and consumes inventory items
- offer-level currency override displays and charges correctly
- bundle purchase workspace shows full contents
- stock-limited rotating category refreshes on rotation step when configured with `shop_rotation`

## Important Public API / Type Changes

### Add

- `ShopPurchaseableDefinition`
- `ShopSingleItemPurchaseableDefinition`
- `ShopBundlePurchaseableDefinition`
- `ShopRewardStackDefinition`
- `ShopCurrencyType`
- `ShopCurrencySpec`
- `ShopCurrencyView`
- `ShopCurrencyRegistry`
- `ShopCategoryRotationDefinition`
- `ShopOfferSortMode`

### Modify

- `ShopOfferDefinition`
- `ShopCategoryDefinition`
- `ShopOfferManager`
- `ShopCategoryManager`
- `ShopReplenishMode`
- `ShopService`
- `ShopService.CategoryView`
- `ShopService.OfferView`
- `ShopAppUiSupport`
- `ShopAppLayouts`

### Remove from offer definition

- `sort_order`
- `enabled`

## Implementation Sequence

1. Introduce typed purchaseable hierarchy.
2. Introduce shop currency abstraction and initial currency types.
3. Add `ShopOfferSortMode` and `ShopCategoryRotationDefinition`.
4. Refactor `ShopCategoryDefinition` to parse `currency`, `offer_sort`, and inline `rotation`.
5. Refactor `ShopOfferDefinition` to canonical `type/category/display_name/price/reward` plus optional `currency`.
6. Add `SHOP_ROTATION` replenish mode.
7. Refactor `ShopService` to:
   - compute rolling visible windows per rotating category
   - compute per-offer rotation remaining time
   - sort visible offers per category sort mode
   - enforce visibility during purchase
8. Refactor `CategoryView` and `OfferView` for currency and rotation metadata.
9. Update shop UI for typed rewards, effective currencies, and rotation timers/order.
10. Convert first-party offer and category JSONs.
11. Run `./gradlew build`, `./gradlew test`, and `./gradlew runGameTestServer`.

## Assumptions And Defaults

- Rotation config lives only inside category JSON.
- Rotating categories use a rolling window over the category’s ordered offers.
- One offer advances per step.
- `visible_count` controls window size.
- Base category offer order is offer id ascending.
- `rotation_time_remaining` sorts visible offers by which one leaves the window next.
- First rotating category is `chartered_rotation`.
- Initial default item currency for `chartered_rotation` is `minecraft:emerald`.
- Offer-level currency override remains supported.
