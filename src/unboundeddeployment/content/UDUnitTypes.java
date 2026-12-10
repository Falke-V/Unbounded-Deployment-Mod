package unboundeddeployment.content;

import arc.graphics.Color;
import arc.util.*;
import mindustry.ai.types.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.entities.pattern.*;
import mindustry.content.*;
import mindustry.graphics.*;
import mindustry.gen.*;
import mindustry.type.*;
import unboundeddeployment.content.type.UDUnitType;
import mindustry.type.weapons.RepairBeamWeapon;


public class UDUnitTypes{
    
    public static UnitType delta;
    public static UnitType omega;
    
    public static void load(){
        //region core
        delta = new UDUnitType("delta"){{
            controller = u -> u.team.isAI() ? new BuilderAI(true, 400f) : new CommandAI();
            isEnemy = false;

            targetBuildingsMobile = false;
            lowAltitude = true;
            flying = true;
            mineSpeed = 9.5f;
            mineTier = 3;
            buildSpeed = 1.25f;
            drag = 0.05f;
            speed = 3.75f;
            rotateSpeed = 21f;
            accel = 0.13f;
            fogRadius = 0f;
            itemCapacity = 90;
            health = 300f;
            engineOffset = 8f;
            hitSize = 11f;

            weapons.add(new Weapon("small-mount-weapon"){{
                top = false;
                reload = 10f;
                x = 2.27f;
                y = 1.7f;
                shoot = new ShootSpread(){{
                    shots = 2;
                    shotDelay = 3f;
                    spread = 2f;
                }};

                inaccuracy = 3f;
                shootSound = Sounds.shootAlpha;
                shootSoundVolume = 0.4f;

                bullet = new LaserBoltBulletType(4.0f, 11){{
                    scaleKeepVelocity = true;
                    width = 1.5f;
                    height = 5f;
                    hitEffect = despawnEffect = Fx.hitBulletColor;
                    trailWidth = 1.2f;
                    trailLength = 4;
                    shootEffect = Fx.shootSmallColor;
                    smokeEffect = Fx.hitLaserColor;
                    backColor = trailColor = Pal.yellowBoltFront;
                    hitColor = Pal.yellowBoltFront;
                    frontColor = Color.white;
                    lightColor = Pal.yellowBoltFront;

                    lifetime = 80f;
                    buildingDamageMultiplier = 0.01f;
                    homingPower = 0.05f;
                }};
            }});
            weapons.add(new Weapon("unbounded-deployment-small-beam-weapon"){{
                top = false;
                shake = 1.2f;
                shootY = 4f;
                x = 0f;
                mirror = false;
                reload = 100f;
                recoil = 1.5f;
                shootSound = Sounds.shootLaser;
                soundPitchMin = 2.0f;

                bullet = new LaserBulletType(){{
                    damage = 25f;
                    recoil = 0f;
                    sideAngle = 0f;
                    sideWidth = 0f;
                    sideLength = 0f;
                    length = 150f;
                    colors = new Color[]{Pal.yellowBoltFront.cpy().a(0.4f), Pal.yellowBoltFront, Color.white};
                    buildingDamageMultiplier = 0.02f;
                }};
            }});
        }};
        
        
        //region core
        omega = new UDUnitType("omega"){{
            // false отключает принудительный фокус ИИ на починке зданий в ущерб бою
            controller = u -> u.team.isAI() ? new BuilderAI(false, 400f) : new CommandAI();
            isEnemy = false;

            targetBuildingsMobile = false;
            lowAltitude = true;
            flying = true;
            mineSpeed = 10.5f;
            mineTier = 3;
            buildSpeed = 1.35f;
            drag = 0.05f;
            speed = 4f;
            rotateSpeed = 25f;
            accel = 0.13f;
            fogRadius = 0f;
            itemCapacity = 110;
            health = 400f;
            engineSize = 0f;
            setEnginesMirror(
                new UnitEngine(4.2f, -10.5f, 2.2f, -105f)
            );

            hitSize = 11f;

            // 1. Ракеты: приоритет врагам, затем лечение зданий
            weapons.add(new Weapon(""){{
                top = false;
                reload = 20f;
                x = 2.27f;
                y = 1.7f;
                autoTarget = true;
                shoot = new ShootSpread(){{
                    shots = 2;
                    shotDelay = 3f;
                    spread = 2f;
                }};

                inaccuracy = 3f;
                shootSound = Sounds.shootMissile;

                bullet = new MissileBulletType(4.0f, 12){{
                    width = 8f;
                    height = 8f;
                    shrinkY = 0f;
                    drag = -0.003f;
                    homingRange = 60f;
                    homingPower = 0.08f;
                    keepVelocity = false;
                    splashDamageRadius = 25f;
                    splashDamage = 10f;
                    lifetime = 75f;

                    backColor = Pal.heal;
                    frontColor = Color.white;
                    trailColor = Pal.heal;
                    hitEffect = Fx.hitLaser;
                    despawnEffect = Fx.hitLaser;

                    collidesTeam = true;
                    healPercent = 0.5f;
                    buildingDamageMultiplier = 0.01f;
                }};
            }
                @Override
                protected Teamc findTarget(Unit u, float x, float y, float range, boolean air, boolean ground) {
                    // Сначала ищем ближайшего врага
                    Teamc enemy = Units.closestTarget(u.team, x, y, range + Math.abs(shootY),
                        e -> e.checkTarget(air, ground),
                        t -> ground && (u.team != t.team)
                    );
                    if (enemy != null) return enemy;

                    // Если врагов нет — ищем повреждённое союзное здание
                    if (ground) {
                        return Units.findDamagedTile(u.team, x, y);
                    }
                    return null;
                }
            });

            // 2. Лазер: приоритет врагам, затем лечение зданий
            weapons.add(new Weapon(""){{
                top = false;
                shake = 1.2f;
                shootY = 4f;
                x = 0f;
                mirror = false;
                reload = 100f;
                recoil = 1.5f;
                autoTarget = true;
                shootSound = Sounds.shootLaser;
                soundPitchMin = 2.0f;

                bullet = new LaserBulletType(){{
                    damage = 45f;
                    recoil = 0f;
                    sideAngle = 20f;
                    sideWidth = 1.5f;
                    sideLength = 40f;
                    length = 375f;
                    width = 18f;
                    lifetime = 16f;

                    colors = new Color[]{Pal.heal.cpy().a(0.4f), Pal.heal, Color.white};
                    hitColor = Pal.heal;
                    lightColor = Pal.heal;
                    hitEffect = Fx.hitLaser;

                    collidesTeam = true;
                    healPercent = 2f;
                    buildingDamageMultiplier = 0.01f;
                }};
            }
                @Override
                protected Teamc findTarget(Unit u, float x, float y, float range, boolean air, boolean ground) {
                    Teamc enemy = Units.closestTarget(u.team, x, y, range + Math.abs(shootY),
                        e -> e.checkTarget(air, ground),
                        t -> ground && (u.team != t.team)


                //region core
        omega = new UDUnitType("omega"){{
            controller = u -> u.team.isAI() ? new BuilderAI(false, 400f) : new CommandAI();
            isEnemy = false;

            targetBuildingsMobile = false;
            lowAltitude = true;
            flying = true;
            mineSpeed = 10.5f;
            mineTier = 3;
            buildSpeed = 1.35f;
            drag = 0.05f;
            speed = 4f;
            rotateSpeed = 25f;
            accel = 0.13f;
            fogRadius = 0f;
            itemCapacity = 110;
            health = 400f;
            engineSize = 0f;
            setEnginesMirror(
                new UnitEngine(4.2f, -10.5f, 2.2f, -105f)
            );

            hitSize = 11f;

            // 1. Ракеты: приоритет врагам, затем лечение зданий в радиусе оружия
            weapons.add(new Weapon(""){{
                top = false;
                reload = 20f;
                x = 2.27f;
                y = 1.7f;
                autoTarget = true;
                shoot = new ShootSpread(){{
                    shots = 2;
                    shotDelay = 3f;
                    spread = 2f;
                }};

                inaccuracy = 3f;
                shootSound = Sounds.shootMissile;

                bullet = new MissileBulletType(4.0f, 12){{
                    width = 8f;
                    height = 8f;
                    shrinkY = 0f;
                    drag = -0.003f;
                    homingRange = 60f;
                    homingPower = 0.08f;
                    keepVelocity = false;
                    splashDamageRadius = 25f;
                    splashDamage = 10f;
                    lifetime = 75f;

                    backColor = Pal.heal;
                    frontColor = Color.white;
                    trailColor = Pal.heal;
                    hitEffect = Fx.hitLaser;
                    despawnEffect = Fx.hitLaser;

                    collidesTeam = true;
                    healPercent = 0.5f;
                    buildingDamageMultiplier = 0.01f;
                }};
            }
                @Override
                protected Teamc findTarget(Unit u, float x, float y, float range, boolean air, boolean ground) {
                    float totalRange = range + Math.abs(shootY);
                    Teamc enemy = Units.closestTarget(u.team, x, y, totalRange,
                        e -> e.checkTarget(air, ground),
                        t -> ground && (u.team != t.team)
                    );
                    if (enemy != null) return enemy;

                    if (ground) {
                        var tile = Units.findDamagedTile(u.team, x, y);
                        if (tile != null && tile.within(x, y, totalRange)) {
                            return tile;
                        }
                    }
                    return null;
                }
            });

            // 2. Лазер: приоритет врагам, затем лечение зданий в радиусе оружия
            weapons.add(new Weapon(""){{
                top = false;
                shake = 1.2f;
                shootY = 4f;
                x = 0f;
                mirror = false;
                reload = 100f;
                recoil = 1.5f;
                autoTarget = true;
                shootSound = Sounds.shootLaser;
                soundPitchMin = 2.0f;

                bullet = new LaserBulletType(){{
                    damage = 45f;
                    recoil = 0f;
                    sideAngle = 20f;
                    sideWidth = 1.5f;
                    sideLength = 40f;
                    length = 375f;
                    width = 18f;
                    lifetime = 16f;

                    colors = new Color[]{Pal.heal.cpy().a(0.4f), Pal.heal, Color.white};
                    hitColor = Pal.heal;
                    lightColor = Pal.heal;
                    hitEffect = Fx.hitLaser;

                    collidesTeam = true;
                    healPercent = 2f;
                    buildingDamageMultiplier = 0.01f;
                }};
            }
                @Override
                protected Teamc findTarget(Unit u, float x, float y, float range, boolean air, boolean ground) {
                    float totalRange = range + Math.abs(shootY);
                    Teamc enemy = Units.closestTarget(u.team, x, y, totalRange,
                        e -> e.checkTarget(air, ground),
                        t -> ground && (u.team != t.team)
                    );
                    if (enemy != null) return enemy;

                    if (ground) {
                        var tile = Units.findDamagedTile(u.team, x, y);
                        if (tile != null && tile.within(x, y, totalRange)) {
                            return tile;
                        }
                    }
                    return null;
                }
            });

            // 3. Ремонтный луч: чинит только юнитов
            weapons.add(new RepairBeamWeapon(){{
                widthSinMag = 0.11f;
                reload = 20f;
                x = 0f;
                y = 4f;
                rotate = false;
                shootY = 0f;
                beamWidth = 0.7f;
                repairSpeed = 0.5f;
                fractionRepairSpeed = 0.06f;
                aimDst = 0f;
                shootCone = 15f;
                mirror = false;

                targetUnits = true;
                targetBuildings = false;
                autoTarget = true;
                controllable = false;
                laserColor = Pal.heal;
                healColor = Pal.heal;

                bullet = new BulletType(){{
                    maxRange = 50f;
                }};
            }});
        }};

    }
}
