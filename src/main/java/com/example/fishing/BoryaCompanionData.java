package com.example.fishing;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.EnumMap;
import java.util.Map;

public class BoryaCompanionData {

    public enum FishType {
        CARP("Карась", 10, 5, false, Items.COD),
        PERCH("Окунь", 18, 10, false, Items.SALMON),
        PIKE("Щука", 35, 18, false, Items.TROPICAL_FISH),
        GOLDEN_CRUCIAN("Золотой карась", 120, 45, true, Items.PUFFERFISH);

        public final String displayName;
        public final int sellPrice;
        public final int friendshipGain;
        public final boolean rare;
        public final Item mcItem;

        FishType(String displayName, int sellPrice, int friendshipGain, boolean rare, Item mcItem) {
            this.displayName = displayName;
            this.sellPrice = sellPrice;
            this.friendshipGain = friendshipGain;
            this.rare = rare;
            this.mcItem = mcItem;
        }
    }

    public enum UpgradeType {
        ROD("Удочка", "Шанс редкого улова (+4%/ур.)", 50, 5),
        BAIT("Наживка", "Быстрее клёв (-0.5с/ур.)", 40, 5),
        GEAR("Снаряжение", "Больше улова и цена (+15%/ур.)", 60, 5), GARDEN_HOE("Мотыга", "Больше урожая (+2 шт/ур.)", 45, 5), GARDEN_SEEDS("Семена", "Новые культуры на грядке", 55, 3), GARDEN_WATERING("Лейка", "Ускоренный рост культур", 65, 3);

        public final String title;
        public final String effectDesc;
        public final int baseCost;
        public final int maxLevel;

        UpgradeType(String title, String effectDesc, int baseCost, int maxLevel) {
            this.title = title;
            this.effectDesc = effectDesc;
            this.baseCost = baseCost;
            this.maxLevel = maxLevel;
        }

        public int getNextCost(int currentLevel) {
            return (int) Math.round(baseCost * Math.pow(1.6, currentLevel));
        }
    }

    public enum FriendshipRank {
        ACQUAINTANCE("Знакомый", 0),
        BUDDY("Приятель", 50),
        BRO("Бро", 150),
        BEST_FRIEND("Лучший друг", 350);

        public final String title;
        public final int minPoints;

        FriendshipRank(String title, int minPoints) {
            this.title = title;
            this.minPoints = minPoints;
        }

        public static FriendshipRank fromPoints(int points) {
            FriendshipRank result = ACQUAINTANCE;
            for (FriendshipRank r : values()) {
                if (points >= r.minPoints) result = r;
            }
            return result;
        }
    }

    public enum FishingState {
        IDLE("Ожидание — можно закидывать"),
        WAITING("Поплавок в воде... ждём клёва"),
        BITING("КЛЮЁТ! Жми «Подсечь»!");

        public final String label;

        FishingState(String label) {
            this.label = label;
        }
    }

    public int currency = 0;
    public int friendshipPoints = 0;

    public int rodLevel = 0;
    public int baitLevel = 0;
    public int gearLevel = 0;
	public int gardenHoeLevel = 0;
	public int gardenSeedsLevel = 0;
	public int gardenWateringLevel = 0;
    public boolean hasRod = false;

    public FishingState fishingState = FishingState.IDLE;
    public final Map<FishType, Integer> caughtFish = new EnumMap<>(FishType.class);

    public BoryaCompanionData() {
        for (FishType type : FishType.values()) {
            caughtFish.put(type, 0);
        }
    }

    public int getUpgradeLevel(UpgradeType type) {
        return switch (type) {
            case ROD -> rodLevel;
            case BAIT -> baitLevel;
            case GEAR -> gearLevel;
			case GARDEN_HOE -> gardenHoeLevel;
			case GARDEN_SEEDS -> gardenSeedsLevel;
			case GARDEN_WATERING -> gardenWateringLevel;
        };
    }

    public void incrementUpgrade(UpgradeType type) {
        switch (type) {
            case ROD -> rodLevel++;
            case BAIT -> baitLevel++;
            case GEAR -> gearLevel++;
			case GARDEN_HOE -> gardenHoeLevel++;
			case GARDEN_SEEDS -> gardenSeedsLevel++;
			case GARDEN_WATERING -> gardenWateringLevel++;
        }
    }

    public FriendshipRank getRank() {
        return FriendshipRank.fromPoints(friendshipPoints);
    }

    public float getFriendshipLuckBonus() {
        return switch (getRank()) {
            case ACQUAINTANCE -> 0.0f;
            case BUDDY -> 0.05f;
            case BRO -> 0.10f;
            case BEST_FRIEND -> 0.15f;
        };
    }

    public int getTotalFishCount() {
        int total = 0;
        for (int c : caughtFish.values()) total += c;
        return total;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Currency", currency);
        tag.putInt("Friendship", friendshipPoints);
        tag.putInt("RodLevel", rodLevel);
        tag.putInt("BaitLevel", baitLevel);
        tag.putInt("GearLevel", gearLevel);
		tag.putInt("GardenHoeLevel", gardenHoeLevel);
		tag.putInt("GardenSeedsLevel", gardenSeedsLevel);
		tag.putInt("GardenWateringLevel", gardenWateringLevel);
        tag.putBoolean("HasRod", hasRod);
        tag.putInt("FishingState", fishingState.ordinal());

        CompoundTag fishTag = new CompoundTag();
        for (FishType type : FishType.values()) {
            fishTag.putInt(type.name(), caughtFish.getOrDefault(type, 0));
        }
        tag.put("CaughtFish", fishTag);
        return tag;
    }

    public void load(CompoundTag tag) {
        currency = tag.getInt("Currency");
        friendshipPoints = tag.getInt("Friendship");
        rodLevel = tag.getInt("RodLevel");
        baitLevel = tag.getInt("BaitLevel");
        gearLevel = tag.getInt("GearLevel");
		gardenHoeLevel = tag.getInt("GardenHoeLevel");
		gardenSeedsLevel = tag.getInt("GardenSeedsLevel");
		gardenWateringLevel = tag.getInt("GardenWateringLevel");
        hasRod = tag.getBoolean("HasRod");

        int ord = tag.getInt("FishingState");
        FishingState[] states = FishingState.values();
        fishingState = (ord >= 0 && ord < states.length) ? states[ord] : FishingState.IDLE;

        CompoundTag fishTag = tag.getCompound("CaughtFish");
        for (FishType type : FishType.values()) {
            caughtFish.put(type, fishTag.getInt(type.name()));
        }
    }

    public void writeBuf(RegistryFriendlyByteBuf buf) {
        buf.writeInt(currency);
        buf.writeInt(friendshipPoints);
        buf.writeInt(rodLevel);
        buf.writeInt(baitLevel);
        buf.writeInt(gearLevel);
		buf.writeInt(gardenHoeLevel);
		buf.writeInt(gardenSeedsLevel);
		buf.writeInt(gardenWateringLevel);
        buf.writeBoolean(hasRod);
        buf.writeEnum(fishingState);
        for (FishType type : FishType.values()) {
            buf.writeInt(caughtFish.getOrDefault(type, 0));
        }
    }

    public static BoryaCompanionData readBuf(RegistryFriendlyByteBuf buf) {
        BoryaCompanionData data = new BoryaCompanionData();
        data.currency = buf.readInt();
        data.friendshipPoints = buf.readInt();
        data.rodLevel = buf.readInt();
        data.baitLevel = buf.readInt();
        data.gearLevel = buf.readInt();
		data.gardenHoeLevel = buf.readInt();
		data.gardenSeedsLevel = buf.readInt();
		data.gardenWateringLevel = buf.readInt();
        data.hasRod = buf.readBoolean();
        data.fishingState = buf.readEnum(FishingState.class);
        for (FishType type : FishType.values()) {
            data.caughtFish.put(type, buf.readInt());
        }
        return data;
    }
}
