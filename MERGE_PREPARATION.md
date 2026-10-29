# Merge preparation: feat/mob-integration into master

Proposed pull request title: **Integrate mob interactions, food and fishing, and revised plains villages**

The branch updates wildlife interactions and spawning, replaces plains village
templates, removes retired content, and adapts Matcha food and regional fishing
to Minecraft 1.21.1. Meals heal independently, hunger no longer depletes, and the
Angler's Almanac describes the fishing regions.

Merge preparation fixes Grapevine Fields feature ordering, registers the missing
Creaking Fish, corrects berry ingredients and the chest recipe, and repairs the
piglin item tag. Datagen now checks fishing registrations and decodes Redux
recipes in addition to its existing worldgen and asset validation. CI runs
datagen before building. Imported Matcha attribution and its license are
included in the mod jar.

Unused Matcha spawn mechanics, predicates, and gamerules are preserved in
`reference/matcha-26.2/` outside packaged resources. They require a deliberate
port from newer Minecraft versions and previously produced resource loading
errors. No project load or tick tag invokes them.

## Validation

- `./gradlew runDatagen` passes all terrain presets and seeds, structure and
  biome checks, asset references, fishing registrations, and 154 Redux recipes.
- A second datagen run writes zero files.
- `./gradlew clean build` passes all 100 required GameTests and creates the
  remapped mod jar and sources jar.
- The fetched target is `origin/master` at `f9af6af`. Git's merge simulation
  reports no conflicts for both the committed branch and a temporary snapshot
  including every uncommitted change. The merge preserves the complete source
  tree. Local `master` was stale at `6737a2c`.
- The remapped jar contains the Creaking Fish model and texture, recipe data,
  attribution, and license, with no duplicate entries or archived resources.
- Local command logs are `build/datagen-validation.log` and
  `build/build-validation.log`.

## Completing the merge

The working tree includes pre-existing, uncommitted source, asset, structure,
and generated-resource changes. Review and commit these together with the
validation fixes before opening the pull request. Preserve the generated food
resources and the imported license, texture, and catalog files in that commit.

After committing, fetch again and repeat the merge check against the current
target if it has advanced:

```sh
git fetch origin
git merge-tree --write-tree HEAD origin/master
```

Push `feat/mob-integration` and open the pull request against `master`; allow CI
to finish before merging. This preparation does not push or merge the branch.

## Remaining diagnostics

Minecraft logs missing data fixers for custom entities and warnings about
retired block IDs. Datagen also logs missing biome filters on existing themed
features. These diagnostics do not fail the validated commands above.
