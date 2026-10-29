#If the ender dragon is killed, we run to check the spawn with the safe surface predicate
execute if score gamerule gamerule_safe_surface matches 1 run execute as @e[type=#matcha:mundane_hostiles,tag=!SpawnChecked] run function matcha:mechanics/spawn_mechanic/safe_surface
#Otherwise, we just check to see if it is a sky spawn.
execute unless score gamerule gamerule_safe_surface matches 1 run execute as @e[type=#matcha:mundane_hostiles,tag=!SpawnChecked] run function matcha:mechanics/spawn_mechanic/check_mob_spawn
