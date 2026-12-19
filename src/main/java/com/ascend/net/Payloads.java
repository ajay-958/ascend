package com.ascend.net;

import com.ascend.Ascend;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The packets sent between the game client and the server. */
public final class Payloads {
	private Payloads() {}

	// ======================================================= server -> client

	/** Full status of the player (PlayerData as NBT plus extra info like the nearest Gate). */
	public record Sync(CompoundTag tag) implements CustomPacketPayload {
		public static final Type<Sync> TYPE = new Type<>(Ascend.id("sync"));
		public static final StreamCodec<ByteBuf, Sync> CODEC = ByteBufCodecs.COMPOUND_TAG.map(Sync::new, Sync::tag);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A blue System window pop-up, like "[Level Up!]". */
	public record SystemMessage(String title, String body, int color) implements CustomPacketPayload {
		public static final Type<SystemMessage> TYPE = new Type<>(Ascend.id("system_message"));
		public static final StreamCodec<ByteBuf, SystemMessage> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, SystemMessage::title,
				ByteBufCodecs.STRING_UTF8, SystemMessage::body,
				ByteBufCodecs.INT, SystemMessage::color,
				SystemMessage::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Client-side visual effect. kind 0 = screen shake, 1 = impact frame (white), 2 = impact (red, you got hit), 3 = impact (violet). */
	public record Fx(int kind, float strength) implements CustomPacketPayload {
		public static final Type<Fx> TYPE = new Type<>(Ascend.id("fx"));
		public static final StreamCodec<ByteBuf, Fx> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Fx::kind,
				ByteBufCodecs.FLOAT, Fx::strength,
				Fx::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Draw a coloured aura on an entity for some ticks (0 = stop). */
	public record Aura(int entityId, int color, int ticks) implements CustomPacketPayload {
		public static final Type<Aura> TYPE = new Type<>(Ascend.id("aura"));
		public static final StreamCodec<ByteBuf, Aura> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Aura::entityId,
				ByteBufCodecs.INT, Aura::color,
				ByteBufCodecs.VAR_INT, Aura::ticks,
				Aura::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Play a fight animation (see com.ascend.Anim) on an entity. */
	public record Anim(int entityId, int anim) implements CustomPacketPayload {
		public static final Type<Anim> TYPE = new Type<>(Ascend.id("anim"));
		public static final StreamCodec<ByteBuf, Anim> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Anim::entityId,
				ByteBufCodecs.VAR_INT, Anim::anim,
				Anim::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	// ======================================================= client -> server

	/** Spend stat points. stat: 0 STR, 1 AGI, 2 VIT, 3 INT, 4 SENSE */
	public record SpendPoint(int stat, int amount) implements CustomPacketPayload {
		public static final Type<SpendPoint> TYPE = new Type<>(Ascend.id("spend_point"));
		public static final StreamCodec<ByteBuf, SpendPoint> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, SpendPoint::stat,
				ByteBufCodecs.VAR_INT, SpendPoint::amount,
				SpendPoint::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** 2.36: an achievement was just unlocked (the client shows the toast). */
	public record AchievementUnlocked(String id) implements CustomPacketPayload {
		public static final Type<AchievementUnlocked> TYPE = new Type<>(Ascend.id("achievement"));
		public static final StreamCodec<ByteBuf, AchievementUnlocked> CODEC = ByteBufCodecs.STRING_UTF8.map(AchievementUnlocked::new, AchievementUnlocked::id);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** 2.32: party members for the HUD: "name|hp|max|level|color|distance;..." ("" = no party). */
	public record PartyHud(String data) implements CustomPacketPayload {
		public static final Type<PartyHud> TYPE = new Type<>(Ascend.id("party_hud"));
		public static final StreamCodec<ByteBuf, PartyHud> CODEC = ByteBufCodecs.STRING_UTF8.map(PartyHud::new, PartyHud::data);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** 2.31: the music track to play ("" = none, vanilla music). */
	public record MusicCue(String track) implements CustomPacketPayload {
		public static final Type<MusicCue> TYPE = new Type<>(Ascend.id("music_cue"));
		public static final StreamCodec<ByteBuf, MusicCue> CODEC = ByteBufCodecs.STRING_UTF8.map(MusicCue::new, MusicCue::track);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** 2.28 Settings and tutorial: key 0 fx level, 1 option flags, 2 tutorial control (0 skip, 1 restart), 3 tutorial event (0 opened Status, 1 opened Guide). */
	public record SetOption(int key, int value) implements CustomPacketPayload {
		public static final Type<SetOption> TYPE = new Type<>(Ascend.id("set_option"));
		public static final StreamCodec<ByteBuf, SetOption> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, SetOption::key,
				ByteBufCodecs.VAR_INT, SetOption::value,
				SetOption::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A skill key was pressed. slot: 0 Overdrive, 1 skill A, 2 skill B, 3 ultimate, 4 Ruler's Authority */
	public record UseSkill(int slot) implements CustomPacketPayload {
		public static final Type<UseSkill> TYPE = new Type<>(Ascend.id("use_skill"));
		public static final StreamCodec<ByteBuf, UseSkill> CODEC = ByteBufCodecs.VAR_INT.map(UseSkill::new, UseSkill::slot);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** 2.25 Shadow Army screen: action 0 order, 1 rename, 2 release, 3 summon all, 4 recall all. */
	public record ArmyAction(int action, int index, String text) implements CustomPacketPayload {
		public static final Type<ArmyAction> TYPE = new Type<>(Ascend.id("army_action"));
		public static final StreamCodec<ByteBuf, ArmyAction> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, ArmyAction::action,
				ByteBufCodecs.VAR_INT, ArmyAction::index,
				ByteBufCodecs.STRING_UTF8, ArmyAction::text,
				ArmyAction::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Picked a class: starts the Job Change trial. */
	public record ChooseJob(String job) implements CustomPacketPayload {
		public static final Type<ChooseJob> TYPE = new Type<>(Ascend.id("choose_job"));
		public static final StreamCodec<ByteBuf, ChooseJob> CODEC = ByteBufCodecs.STRING_UTF8.map(ChooseJob::new, ChooseJob::job);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Equip a title ("" to unequip). */
	public record EquipTitle(String title) implements CustomPacketPayload {
		public static final Type<EquipTitle> TYPE = new Type<>(Ascend.id("equip_title"));
		public static final StreamCodec<ByteBuf, EquipTitle> CODEC = ByteBufCodecs.STRING_UTF8.map(EquipTitle::new, EquipTitle::title);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Take off ring (0) or amulet (1). */
	public record Unequip(int slot) implements CustomPacketPayload {
		public static final Type<Unequip> TYPE = new Type<>(Ascend.id("unequip"));
		public static final StreamCodec<ByteBuf, Unequip> CODEC = ByteBufCodecs.VAR_INT.map(Unequip::new, Unequip::slot);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Buy shop item by index. */
	public record Buy(int index) implements CustomPacketPayload {
		public static final Type<Buy> TYPE = new Type<>(Ascend.id("buy"));
		public static final StreamCodec<ByteBuf, Buy> CODEC = ByteBufCodecs.VAR_INT.map(Buy::new, Buy::index);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Craft a System Forge recipe by index. */
	public record ForgeItem(int index) implements CustomPacketPayload {
		public static final Type<ForgeItem> TYPE = new Type<>(Ascend.id("forge"));
		public static final StreamCodec<ByteBuf, ForgeItem> CODEC = ByteBufCodecs.VAR_INT.map(ForgeItem::new, ForgeItem::index);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Spend all stat points automatically for the player's class. */
	public record AutoAssign(boolean confirm) implements CustomPacketPayload {
		public static final Type<AutoAssign> TYPE = new Type<>(Ascend.id("auto_assign"));
		public static final StreamCodec<ByteBuf, AutoAssign> CODEC = ByteBufCodecs.BOOL.map(AutoAssign::new, AutoAssign::confirm);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Refund all spent stat points. */
	public record Respec(boolean confirm) implements CustomPacketPayload {
		public static final Type<Respec> TYPE = new Type<>(Ascend.id("respec"));
		public static final StreamCodec<ByteBuf, Respec> CODEC = ByteBufCodecs.BOOL.map(Respec::new, Respec::confirm);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
