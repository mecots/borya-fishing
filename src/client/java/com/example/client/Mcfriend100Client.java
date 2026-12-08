package com.example.client;

import com.example.network.BoryaPackets;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class Mcfriend100Client implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		KeyMapping openBoryaMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.mcfriend-100.borya_menu",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_G,
				"category.mcfriend-100"
		));

		KeyMapping openHusbandry = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mcfriend-100.husbandry", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.mcfriend-100"));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openHusbandry.consumeClick()) {
				if (client.player != null && client.screen == null) client.setScreen(new BoryaHusbandryScreen());
			}
			while (openBoryaMenu.consumeClick()) {
				if (client.player != null && client.screen == null) {
					ClientPlayNetworking.send(new BoryaPackets.OpenMenuPayload());
				}
			}
		});

		ClientPlayNetworking.registerGlobalReceiver(BoryaPackets.SyncPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> {
				var mc = context.client();
				if (payload.openScreen()) {
					mc.setScreen(new BoryaMenuScreen(payload.entityId(), payload.data()));
				} else if (mc.screen instanceof BoryaMenuScreen screen && screen.getEntityId() == payload.entityId()) {
					screen.updateData(payload.data());
				}
			});
		});

		ClientPlayNetworking.registerGlobalReceiver(BoryaPackets.FeedbackPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> {
				var mc = context.client();
				if (mc.screen instanceof BoryaMenuScreen screen && screen.getEntityId() == payload.entityId()) {
					screen.onServerFeedback(payload.triggerPetAnim(), payload.message());
				}
			});
		});
	}
}
