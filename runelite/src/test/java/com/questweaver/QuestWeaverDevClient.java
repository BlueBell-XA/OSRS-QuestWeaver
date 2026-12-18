package com.questweaver;

import com.questhelper.QuestWeaverPlugin;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class QuestWeaverDevClient
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(QuestWeaverPlugin.class);
		RuneLite.main(args);
	}
}
