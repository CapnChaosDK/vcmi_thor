/*
 * CAndroidVMHelper.cpp, part of VCMI engine
 *
 * Authors: listed in file AUTHORS in main folder
 *
 * License: GNU General Public License v2.0 or later
 * Full text of license available in license.txt file, in main folder
 *
 */
#include "CAndroidVMHelper.h"
#include "texts/TextOperations.h"

#include <bit>

#ifdef VCMI_ANDROID
static JavaVM * vmCache = nullptr;

/// cached java classloader so that we can find our classes from other threads
static jobject vcmiClassLoader;
static jmethodID vcmiFindClassMethod;

bool CAndroidVMHelper::alwaysUseLoadedClass = false;

void CAndroidVMHelper::cacheVM(JNIEnv * env)
{
	env->GetJavaVM(&vmCache);
}

CAndroidVMHelper::CAndroidVMHelper()
{
	auto res = vmCache->GetEnv((void **) &envPtr, JNI_VERSION_1_1);
	if(res == JNI_EDETACHED)
	{
		auto attachRes = vmCache->AttachCurrentThread(&envPtr, nullptr);
		if(attachRes == JNI_OK)
		{
			detachInDestructor = true; // only detach if we actually attached env
		}
	}
	else
	{
		detachInDestructor = false;
	}
}
CAndroidVMHelper::~CAndroidVMHelper()
{
	if(envPtr && detachInDestructor)
	{
		vmCache->DetachCurrentThread();
		envPtr = nullptr;
	}
}

JNIEnv * CAndroidVMHelper::get()
{
	return envPtr;
}

jclass CAndroidVMHelper::findClassloadedClass(const std::string & name)
{
	auto env = get();
	return static_cast<jclass>(env->CallObjectMethod(vcmiClassLoader, vcmiFindClassMethod,
		env->NewStringUTF(name.c_str())));
}

void CAndroidVMHelper::callStaticVoidMethod(const std::string & cls, const std::string & method,
											bool classloaded)
{
	auto env = get();
	auto javaHelper = findClass(cls, classloaded);
	auto methodId = env->GetStaticMethodID(javaHelper, method.c_str(), "()V");
	env->CallStaticVoidMethod(javaHelper, methodId);
}

std::string CAndroidVMHelper::callStaticStringMethod(const std::string & cls, const std::string & method,
													 bool classloaded)
{
	auto env = get();
	auto javaHelper = findClass(cls, classloaded);
	auto methodId = env->GetStaticMethodID(javaHelper, method.c_str(), "()Ljava/lang/String;");
	jstring jres = static_cast<jstring>(env->CallStaticObjectMethod(javaHelper, methodId));
	return std::string(env->GetStringUTFChars(jres, nullptr));
}

void CAndroidVMHelper::callCustomMethod(const std::string & cls, const std::string & method,
										const std::string & signature,
										std::function<void(JNIEnv *, jclass, jmethodID)> fun, bool classloaded)
{
	auto env = get();
	auto javaHelper = findClass(cls, classloaded);
	auto methodId = env->GetStaticMethodID(javaHelper, method.c_str(), signature.c_str());
	fun(env, javaHelper, methodId);
}

namespace
{
	// Context/browser labels are bounded UTF-8, whereas NewStringUTF requires
	// modified UTF-8. Use the existing bridge's UTF-16 pattern for supplementary characters.
	jstring thorJavaString(JNIEnv * env, const std::string & value, std::size_t maximumBytes = 128)
	{
		const auto text = thorBoundedText(value, maximumBytes);
		std::vector<jchar> utf16;
		for(std::size_t offset = 0; offset < text.size();)
		{
			const auto point = TextOperations::getUnicodeCodepoint(text.data() + offset, text.size() - offset);
			if(point <= 0xffff) utf16.push_back(static_cast<jchar>(point));
			else
			{
				utf16.push_back(static_cast<jchar>(0xd800 + ((point - 0x10000) >> 10)));
				utf16.push_back(static_cast<jchar>(0xdc00 + ((point - 0x10000) & 0x3ff)));
			}
			offset += TextOperations::getUnicodeCharacterSize(text[offset]);
		}
		return env->NewString(utf16.data(), static_cast<jsize>(utf16.size()));
	}
}

void CAndroidVMHelper::publishThorContext(std::uint64_t revision, const std::string & contextId,
	const std::string & title, const std::string & status,
	const ThorContextDetails & details, std::uint64_t heroPortraitAssetKey)
{
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorContext",
		"(JLjava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;"
		"Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;J)V",
		[revision, &contextId, &title, &status, &details, heroPortraitAssetKey](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			jstring javaContextId = thorJavaString(env, contextId);
			jstring javaTitle = thorJavaString(env, title);
			jstring javaStatus = thorJavaString(env, status);
			std::array<jstring, THOR_CONTEXT_DETAIL_LINE_COUNT> javaDetails;
			for(std::size_t index = 0; index < details.size(); ++index)
				javaDetails[index] = thorJavaString(env, details[index]);
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), javaContextId, javaTitle, javaStatus,
				javaDetails[0], javaDetails[1], javaDetails[2], javaDetails[3], static_cast<jlong>(heroPortraitAssetKey));
			env->DeleteLocalRef(javaContextId);
			env->DeleteLocalRef(javaTitle);
			env->DeleteLocalRef(javaStatus);
			for(const auto javaDetail : javaDetails)
				env->DeleteLocalRef(javaDetail);
		}, true);
}

void CAndroidVMHelper::rejectThorDialogAction(std::uint64_t revision, ThorAction action)
{
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "rejectThorDialogAction", "(JI)V",
		[revision, action](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), static_cast<jint>(action));
		}, true);
}

void CAndroidVMHelper::publishThorActionState(std::uint64_t revision, std::uint64_t enabledActionMask,
	std::uint64_t activeActionMask)
{
	static_assert(sizeof(jlong) == sizeof(std::uint64_t));
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorActionState", "(JJJ)V",
		[revision, enabledActionMask, activeActionMask](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), std::bit_cast<jlong>(enabledActionMask),
				std::bit_cast<jlong>(activeActionMask));
		}, true);
}

void CAndroidVMHelper::acknowledgeThorCommand(std::uint64_t revision, int command)
{
	if(!ThorExtended::known(command))
		return;
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "acknowledgeThorAction", "(JJI)V",
		[revision, command](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			// Negative keys are feedback-only tags, never legacy action IDs or mask bits.
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), static_cast<jlong>(revision), -command);
		}, true);
}

void CAndroidVMHelper::publishThorLobbyPlayers(std::uint64_t revision, const std::vector<ThorLobbyPlayer> & players)
{
	if(players.size() > PlayerColor::PLAYER_LIMIT_I) return;
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorLobbyPlayers", "(J[I[Ljava/lang/String;)V",
		[revision, &players](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			jclass stringClass = env->FindClass("java/lang/String");
			if(!stringClass) return;
			jintArray data = env->NewIntArray(static_cast<jsize>(players.size() * 2));
			jobjectArray labels = env->NewObjectArray(static_cast<jsize>(players.size() * 5), stringClass, nullptr);
			if(data && labels)
			{
				for(std::size_t i = 0; i < players.size(); ++i)
				{
					const jint values[] = {players[i].slot, players[i].flags};
					env->SetIntArrayRegion(data, static_cast<jsize>(i * 2), 2, values);
					for(std::size_t j = 0; j < 5; ++j)
					{
						const auto & text = players[i].labels[j];
						std::vector<jchar> utf16;
						for(std::size_t offset = 0; offset < text.size();)
						{
							const auto point = TextOperations::getUnicodeCodepoint(text.data() + offset, text.size() - offset);
							if(point <= 0xffff) utf16.push_back(static_cast<jchar>(point));
							else
							{
								utf16.push_back(static_cast<jchar>(0xd800 + ((point - 0x10000) >> 10)));
								utf16.push_back(static_cast<jchar>(0xdc00 + ((point - 0x10000) & 0x3ff)));
							}
							offset += TextOperations::getUnicodeCharacterSize(text[offset]);
						}
						jstring label = env->NewString(utf16.data(), static_cast<jsize>(utf16.size()));
						env->SetObjectArrayElement(labels, static_cast<jsize>(i * 5 + j), label);
						env->DeleteLocalRef(label);
					}
				}
				env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), data, labels);
			}
			if(data) env->DeleteLocalRef(data);
			if(labels) env->DeleteLocalRef(labels);
			env->DeleteLocalRef(stringClass);
		}, true);
}

void CAndroidVMHelper::publishThorMarket(std::uint64_t revision, const ThorMarket & market)
{
	if(!market.valid()) return;
	std::vector<jint> data{1, market.status, market.controllable ? 1 : 0, market.selling, market.buying,
		market.bid, market.offer, market.amount, market.maximum, static_cast<int>(market.rows.size())};
	for(const auto & row : market.rows)
		data.insert(data.end(), {row.id, row.balance, row.sell ? 1 : 0, row.buy ? 1 : 0});
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorMarket", "(J[I[Ljava/lang/String;)V",
		[&](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			jintArray values = env->NewIntArray(static_cast<jsize>(data.size()));
			jclass stringClass = env->FindClass("java/lang/String");
			jobjectArray names = stringClass ? env->NewObjectArray(static_cast<jsize>(market.rows.size()), stringClass, nullptr) : nullptr;
			if(values && names)
			{
				env->SetIntArrayRegion(values, 0, static_cast<jsize>(data.size()), data.data());
				for(std::size_t i = 0; i < market.rows.size(); ++i)
				{
					const auto & text = market.rows[i].name;
					std::vector<jchar> utf16;
					for(std::size_t offset = 0; offset < text.size();)
					{
						const auto point = TextOperations::getUnicodeCodepoint(text.data() + offset, text.size() - offset);
						if(point <= 0xffff)
							utf16.push_back(static_cast<jchar>(point));
						else
						{
							utf16.push_back(static_cast<jchar>(0xd800 + ((point - 0x10000) >> 10)));
							utf16.push_back(static_cast<jchar>(0xdc00 + ((point - 0x10000) & 0x3ff)));
						}
						offset += TextOperations::getUnicodeCharacterSize(text[offset]);
					}
					jstring name = env->NewString(utf16.data(), static_cast<jsize>(utf16.size()));
					if(name)
					{
						env->SetObjectArrayElement(names, static_cast<jsize>(i), name);
						env->DeleteLocalRef(name);
					}
				}
				env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), values, names);
			}
			if(values) env->DeleteLocalRef(values);
			if(names) env->DeleteLocalRef(names);
			if(stringClass) env->DeleteLocalRef(stringClass);
		}, true);
}

void CAndroidVMHelper::publishThorTavern(std::uint64_t revision, const ThorTavern & tavern)
{
	if(!tavern.valid()) return;
	std::vector<jint> data{3, tavern.selected, tavern.invited, tavern.cost, tavern.gold,
		tavern.reason, tavern.controllable ? 1 : 0, tavern.canRecruit ? 1 : 0,
		tavern.canGuild ? 1 : 0, static_cast<int>(tavern.rows.size()), tavern.page};
	std::vector<std::string> labels{tavern.rumor, tavern.town};
	for(const auto & row : tavern.rows)
	{
		data.insert(data.end(), {row.id, row.flags, row.portrait, row.position, static_cast<int>(row.stacks.size()), static_cast<int>(row.skills.size())});
		labels.insert(labels.end(), {row.name, row.description, row.levelClass, row.specialty});
	}
	for(const auto & row : tavern.rows)
	{
		data.insert(data.end(), row.creatures.begin(), row.creatures.end());
		labels.insert(labels.end(), row.stacks.begin(), row.stacks.end());
		data.insert(data.end(), row.skillFrames.begin(), row.skillFrames.end());
		labels.insert(labels.end(), row.skills.begin(), row.skills.end());
	}
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorTavern", "(J[I[Ljava/lang/String;)V",
		[&](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			jintArray values = env->NewIntArray(static_cast<jsize>(data.size()));
			jclass stringClass = env->FindClass("java/lang/String");
			jobjectArray names = stringClass ? env->NewObjectArray(static_cast<jsize>(labels.size()), stringClass, nullptr) : nullptr;
			if(values && names)
			{
				env->SetIntArrayRegion(values, 0, static_cast<jsize>(data.size()), data.data());
				for(std::size_t i = 0; i < labels.size(); ++i)
				{
					const auto & text = labels[i];
					std::vector<jchar> utf16;
					for(std::size_t offset = 0; offset < text.size();)
					{
						const auto point = TextOperations::getUnicodeCodepoint(text.data() + offset, text.size() - offset);
						if(point <= 0xffff)
							utf16.push_back(static_cast<jchar>(point));
						else
						{
							utf16.push_back(static_cast<jchar>(0xd800 + ((point - 0x10000) >> 10)));
							utf16.push_back(static_cast<jchar>(0xdc00 + ((point - 0x10000) & 0x3ff)));
						}
						offset += TextOperations::getUnicodeCharacterSize(text[offset]);
					}
					jstring name = env->NewString(utf16.data(), static_cast<jsize>(utf16.size()));
					if(name)
					{
						env->SetObjectArrayElement(names, static_cast<jsize>(i), name);
						env->DeleteLocalRef(name);
					}
				}
				env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), values, names);
			}
			if(values) env->DeleteLocalRef(values);
			if(names) env->DeleteLocalRef(names);
			if(stringClass) env->DeleteLocalRef(stringClass);
		}, true);
}

void CAndroidVMHelper::publishThorSpellbook(std::uint64_t revision, const ThorSpellbook & book)
{
	if(!book.valid()) return;
	std::vector<jint> data{1, book.hero, book.mana, book.battle ? 1 : 0,
		static_cast<int>(book.schools.size()), static_cast<int>(book.rows.size())};
	data.insert(data.end(), book.schools.begin(), book.schools.end());
	std::vector<std::string> labels{book.heroName};
	labels.insert(labels.end(), book.schoolNames.begin(), book.schoolNames.end());
	for(const auto & row : book.rows)
	{
		data.insert(data.end(), {row.id, row.level, row.cost, row.combat ? 1 : 0, row.castable ? 1 : 0, static_cast<int>(row.schools.size())});
		data.insert(data.end(), row.schools.begin(), row.schools.end());
		labels.push_back(row.name); labels.push_back(row.description);
	}
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorSpellbook", "(J[I[Ljava/lang/String;)V",
		[&](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			jintArray values = env->NewIntArray(static_cast<jsize>(data.size()));
			jclass stringClass = env->FindClass("java/lang/String");
			jobjectArray names = stringClass ? env->NewObjectArray(static_cast<jsize>(labels.size()), stringClass, nullptr) : nullptr;
			if(values && names)
			{
				env->SetIntArrayRegion(values, 0, static_cast<jsize>(data.size()), data.data());
				for(std::size_t i = 0; i < labels.size(); ++i)
				{
					const auto & text = labels[i];
					std::vector<jchar> utf16;
					for(std::size_t offset = 0; offset < text.size();)
					{
						const auto point = TextOperations::getUnicodeCodepoint(text.data() + offset, text.size() - offset);
						if(point <= 0xffff)
							utf16.push_back(static_cast<jchar>(point));
						else
						{
							utf16.push_back(static_cast<jchar>(0xd800 + ((point - 0x10000) >> 10)));
							utf16.push_back(static_cast<jchar>(0xdc00 + ((point - 0x10000) & 0x3ff)));
						}
						offset += TextOperations::getUnicodeCharacterSize(text[offset]);
					}
					jstring name = env->NewString(utf16.data(), static_cast<jsize>(utf16.size()));
					if(name)
					{
						env->SetObjectArrayElement(names, static_cast<jsize>(i), name);
						env->DeleteLocalRef(name);
					}
				}
				env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), values, names);
			}
			if(values) env->DeleteLocalRef(values);
			if(names) env->DeleteLocalRef(names);
			if(stringClass) env->DeleteLocalRef(stringClass);
		}, true);
}

void CAndroidVMHelper::publishThorServicePanel(std::uint64_t revision, const ThorTownServicePanel & panel)
{
	if(!panel.valid()) return;
	std::vector<jint> data{2, panel.kind, panel.owner, panel.cost, panel.gold, static_cast<int>(panel.rows.size()),
		panel.visitorPortrait, panel.replacement, panel.alreadyOwned ? 1 : 0};
	std::vector<std::string> labels{panel.summary, panel.replacementName};
	for(const auto & row : panel.rows)
	{
		data.insert(data.end(), {row.id, row.level, row.actionable ? 1 : 0});
		labels.push_back(row.name);
		labels.push_back(row.description);
	}
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorServicePanel", "(J[I[Ljava/lang/String;)V",
		[&](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			jintArray values = env->NewIntArray(static_cast<jsize>(data.size()));
			jclass stringClass = env->FindClass("java/lang/String");
			jobjectArray names = stringClass ? env->NewObjectArray(static_cast<jsize>(labels.size()), stringClass, nullptr) : nullptr;
			if(values && names)
			{
				env->SetIntArrayRegion(values, 0, static_cast<jsize>(data.size()), data.data());
				for(std::size_t i = 0; i < labels.size(); ++i)
				{
					const auto & text = labels[i];
					std::vector<jchar> utf16;
					for(std::size_t offset = 0; offset < text.size();)
					{
						const auto point = TextOperations::getUnicodeCodepoint(text.data() + offset, text.size() - offset);
						if(point <= 0xffff)
							utf16.push_back(static_cast<jchar>(point));
						else
						{
							utf16.push_back(static_cast<jchar>(0xd800 + ((point - 0x10000) >> 10)));
							utf16.push_back(static_cast<jchar>(0xdc00 + ((point - 0x10000) & 0x3ff)));
						}
						offset += TextOperations::getUnicodeCharacterSize(text[offset]);
					}
					jstring name = env->NewString(utf16.data(), static_cast<jsize>(utf16.size()));
					if(name)
					{
						env->SetObjectArrayElement(names, static_cast<jsize>(i), name);
						env->DeleteLocalRef(name);
					}
				}
				env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), values, names);
			}
			if(values) env->DeleteLocalRef(values);
			if(names) env->DeleteLocalRef(names);
			if(stringClass) env->DeleteLocalRef(stringClass);
		}, true);
}

void CAndroidVMHelper::publishThorBattlePanel(std::uint64_t revision, const ThorBattlePanel & panel, const std::string & hint)
{
	if(!panel.valid())
		return;
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorBattlePanel", "(J[I[Ljava/lang/String;)V",
		[revision, &panel, &hint](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			// Nine header values, then effect triples and turn quadruples. Text starts with the visible hover hint.
			std::vector<jint> data{panel.creatureId, panel.speed, panel.shots, panel.healthPercent,
				panel.defender, panel.commanding, panel.moreEffects,
				static_cast<jint>(panel.effects.size()), static_cast<jint>(panel.turns.size())};
			std::vector<std::string> labels{hint};
			for(const auto & effect : panel.effects)
			{
				data.insert(data.end(), {effect.spellId, effect.duration, effect.polarity});
				labels.push_back(effect.name);
			}
			for(const auto & turn : panel.turns)
			{
				data.insert(data.end(), {turn.creatureId, turn.count, turn.roundOffset, turn.defender});
				labels.push_back(turn.name);
			}
			if(env->PushLocalFrame(16) != JNI_OK)
				return;
			auto stringClass = env->FindClass("java/lang/String");
			auto names = stringClass ? env->NewObjectArray(static_cast<jsize>(labels.size()), stringClass, nullptr) : nullptr;
			auto values = names ? env->NewIntArray(static_cast<jsize>(data.size())) : nullptr;
			if(values)
			{
				env->SetIntArrayRegion(values, 0, static_cast<jsize>(data.size()), data.data());
				for(jsize i = 0; i < static_cast<jsize>(labels.size()) && !env->ExceptionCheck(); ++i)
				{
					auto label = thorJavaString(env, labels[i], i == 0 ? 256 : 128);
					if(label)
						env->SetObjectArrayElement(names, i, label);
				}
				if(!env->ExceptionCheck())
					env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), values, names);
			}
			env->PopLocalFrame(nullptr);
		}, true);
}

void CAndroidVMHelper::publishThorCommands(std::uint64_t revision, const ThorExtended::State & state)
{
	if(!state.valid())
		return;
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorCommands", "(JI[I[I)V",
		[revision, &state](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			jintArray enabled = env->NewIntArray(static_cast<jsize>(state.enabled.size()));
			jintArray active = env->NewIntArray(static_cast<jsize>(state.active.size()));
			if(!enabled || !active)
			{
				if(enabled) env->DeleteLocalRef(enabled);
				if(active) env->DeleteLocalRef(active);
				return;
			}
			for(std::size_t i = 0; i < state.enabled.size(); ++i)
			{
				const jint value = state.enabled[i];
				env->SetIntArrayRegion(enabled, static_cast<jsize>(i), 1, &value);
			}
			for(std::size_t i = 0; i < state.active.size(); ++i)
			{
				const jint value = state.active[i];
				env->SetIntArrayRegion(active, static_cast<jsize>(i), 1, &value);
			}
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), state.version, enabled, active);
			env->DeleteLocalRef(enabled);
			env->DeleteLocalRef(active);
		}, true);
}

void CAndroidVMHelper::publishThorReference(std::uint64_t revision, const ThorReference & panel)
{
	if(!panel.valid()) return;
	std::vector<jint> data{1, panel.kind, panel.page, panel.pages, panel.selected, panel.textPage,
		panel.textPages, panel.flags, panel.width, panel.height, static_cast<int>(panel.targets.size()), panel.progress};
	data.insert(data.end(), panel.targets.begin(), panel.targets.end());
	std::vector<std::string> text{panel.text};
	text.insert(text.end(), panel.labels.begin(), panel.labels.end());
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorReference", "(J[I[Ljava/lang/String;[B)V",
		[&](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			jintArray values = env->NewIntArray(static_cast<jsize>(data.size()));
			jclass stringClass = env->FindClass("java/lang/String");
			jobjectArray names = stringClass ? env->NewObjectArray(static_cast<jsize>(text.size()), stringClass, nullptr) : nullptr;
			const auto bytes = panel.rgb ? static_cast<jsize>(panel.rgb->size()) : 0;
			jbyteArray pixels = env->NewByteArray(bytes);
			if(values && names && pixels)
			{
				env->SetIntArrayRegion(values, 0, static_cast<jsize>(data.size()), data.data());
				for(std::size_t i = 0; i < text.size(); ++i)
				{
					jstring label = thorJavaString(env, text[i], i == 0 ? 384 : 128);
					env->SetObjectArrayElement(names, static_cast<jsize>(i), label);
					env->DeleteLocalRef(label);
				}
				if(bytes) env->SetByteArrayRegion(pixels, 0, bytes, reinterpret_cast<const jbyte *>(panel.rgb->data()));
				env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), values, names, pixels);
			}
			if(values) env->DeleteLocalRef(values);
			if(names) env->DeleteLocalRef(names);
			if(pixels) env->DeleteLocalRef(pixels);
			if(stringClass) env->DeleteLocalRef(stringClass);
		}, true);
}

void CAndroidVMHelper::publishThorConstruction(std::uint64_t revision, const ThorConstruction & panel)
{
	if(!panel.valid())
		return;
	std::vector<jint> data{1, panel.faction, static_cast<int>(panel.resources.size()), static_cast<int>(panel.rows.size())};
	std::vector<std::string> labels;
	for(const auto & resource : panel.resources)
	{
		data.insert(data.end(), {resource.id, resource.have});
		labels.push_back(resource.name);
	}
	for(const auto & row : panel.rows)
	{
		data.push_back(row.building);
		data.insert(data.end(), row.costs.begin(), row.costs.end());
		labels.push_back(row.reason);
		labels.push_back(row.description);
	}
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorConstruction", "(J[I[Ljava/lang/String;)V",
		[&](JNIEnv * env, jclass cls, jmethodID method)
		{
			if(env->PushLocalFrame(4) < 0)
				return;
			auto values = env->NewIntArray(static_cast<jsize>(data.size()));
			auto strings = env->FindClass("java/lang/String");
			auto names = strings ? env->NewObjectArray(static_cast<jsize>(labels.size()), strings, nullptr) : nullptr;
			if(values && names)
			{
				env->SetIntArrayRegion(values, 0, static_cast<jsize>(data.size()), data.data());
				for(jsize i = 0; i < static_cast<jsize>(labels.size()) && !env->ExceptionCheck(); ++i)
				{
					auto text = thorJavaString(env, labels[i], 384);
					if(text)
					{
						env->SetObjectArrayElement(names, i, text);
						env->DeleteLocalRef(text);
					}
				}
				if(!env->ExceptionCheck())
					env->CallStaticVoidMethod(cls, method, static_cast<jlong>(revision), values, names);
			}
			env->PopLocalFrame(nullptr);
		}, true);
}

void CAndroidVMHelper::publishThorBrowser(std::uint64_t revision, int page, int pageCount,
	const std::vector<ThorBrowserEntry> & entries)
{
	if(entries.size() > THOR_MAX_TOWN_HALL_BUILDINGS)
		return;
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorBrowser", "(JII[I[Ljava/lang/String;[I)V",
		[revision, page, pageCount, &entries](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			const auto size = static_cast<jsize>(entries.size());
			jintArray targets = env->NewIntArray(size);
			jintArray flags = env->NewIntArray(size);
			jclass stringClass = env->FindClass("java/lang/String");
			jobjectArray labels = env->NewObjectArray(size, stringClass, nullptr);
			for(jsize index = 0; index < size; ++index)
			{
				const auto & entry = entries[index];
				const jint target = entry.target;
				const jint state = (entry.enabled ? 1 : 0) | (entry.selected ? 2 : 0)
					| (entry.completed ? 4 : 0);
				env->SetIntArrayRegion(targets, index, 1, &target);
				env->SetIntArrayRegion(flags, index, 1, &state);
				jstring label = thorJavaString(env, entry.label);
				env->SetObjectArrayElement(labels, index, label);
				env->DeleteLocalRef(label);
			}
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision),
				static_cast<jint>(page), static_cast<jint>(pageCount), targets, labels, flags);
			env->DeleteLocalRef(targets);
			env->DeleteLocalRef(flags);
			env->DeleteLocalRef(labels);
			env->DeleteLocalRef(stringClass);
		}, true);
}

void CAndroidVMHelper::publishThorRecruitment(std::uint64_t revision,
	const ThorRecruitmentSnapshot & recruitment)
{
	if(recruitment.rows.size() > THOR_MAX_RECRUITMENT_ROWS)
		return;
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorRecruitment",
		"(JII[I[I[I[I[I[I[I[I[J[Ljava/lang/String;[Ljava/lang/String;[Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;[I[Ljava/lang/String;)V",
		[revision, &recruitment](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			const auto size = static_cast<jsize>(recruitment.rows.size());
			jintArray targets = env->NewIntArray(size);
			jintArray creatureIds = env->NewIntArray(size);
			jintArray available = env->NewIntArray(size);
			jintArray selected = env->NewIntArray(size);
			jintArray maximum = env->NewIntArray(size);
			jintArray variantIndexes = env->NewIntArray(size);
			jintArray variantCounts = env->NewIntArray(size);
			jintArray flags = env->NewIntArray(size);
			jlongArray visualKeys = env->NewLongArray(size);
			jclass stringClass = env->FindClass("java/lang/String");
			jobjectArray names = env->NewObjectArray(size, stringClass, nullptr);
			jobjectArray unitCosts = env->NewObjectArray(size, stringClass, nullptr);
			jobjectArray selectedCosts = env->NewObjectArray(size, stringClass, nullptr);
			for(jsize index = 0; index < size; ++index)
			{
				const auto & row = recruitment.rows[static_cast<std::size_t>(index)];
				const jint target = row.target, creatureId = row.creatureId;
				const jint availableCount = row.availableCount, selectedAmount = row.selectedAmount;
				const jint maximumAmount = row.maximumAmount, variantIndex = row.variantIndex;
				const jint variantCount = row.variantCount;
				const jint state = (row.enabled ? 1 : 0) | (row.selected ? 2 : 0)
					| (row.armyAvailable ? 4 : 0) | ((row.destination + 1) << 3);
				const jlong visualKey = static_cast<jlong>(row.visualAssetKey);
				env->SetIntArrayRegion(targets, index, 1, &target);
				env->SetIntArrayRegion(creatureIds, index, 1, &creatureId);
				env->SetIntArrayRegion(available, index, 1, &availableCount);
				env->SetIntArrayRegion(selected, index, 1, &selectedAmount);
				env->SetIntArrayRegion(maximum, index, 1, &maximumAmount);
				env->SetIntArrayRegion(variantIndexes, index, 1, &variantIndex);
				env->SetIntArrayRegion(variantCounts, index, 1, &variantCount);
				env->SetIntArrayRegion(flags, index, 1, &state);
				env->SetLongArrayRegion(visualKeys, index, 1, &visualKey);
				jstring name = env->NewStringUTF(row.name.c_str());
				jstring unitCost = env->NewStringUTF(row.unitCost.c_str());
				jstring selectedCost = env->NewStringUTF(row.selectedCost.c_str());
				env->SetObjectArrayElement(names, index, name);
				env->SetObjectArrayElement(unitCosts, index, unitCost);
				env->SetObjectArrayElement(selectedCosts, index, selectedCost);
				env->DeleteLocalRef(name);
				env->DeleteLocalRef(unitCost);
				env->DeleteLocalRef(selectedCost);
			}
			const auto length = static_cast<jsize>(recruitment.preview.size());
			jintArray preview = env->NewIntArray(length);
			if(length)
				env->SetIntArrayRegion(preview, 0, length, recruitment.preview.data());
			const auto count = static_cast<jsize>(recruitment.previewNames.size());
			jobjectArray previewNames = env->NewObjectArray(count, stringClass, nullptr);
			for(jsize index = 0; index < count; ++index)
			{
				jstring label = env->NewStringUTF(recruitment.previewNames[index].c_str());
				env->SetObjectArrayElement(previewNames, index, label);
				env->DeleteLocalRef(label);
			}
			jstring townName = env->NewStringUTF(recruitment.townName.c_str());
			jstring totalCost = env->NewStringUTF(recruitment.totalCost.c_str());
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision),
				static_cast<jint>(recruitment.mode), static_cast<jint>(recruitment.selectedTarget),
				targets, creatureIds, available, selected, maximum, variantIndexes, variantCounts, flags,
				visualKeys, names, unitCosts, selectedCosts, townName, totalCost, preview, previewNames);
			env->DeleteLocalRef(preview);
			env->DeleteLocalRef(previewNames);
			env->DeleteLocalRef(targets);
			env->DeleteLocalRef(creatureIds);
			env->DeleteLocalRef(available);
			env->DeleteLocalRef(selected);
			env->DeleteLocalRef(maximum);
			env->DeleteLocalRef(variantIndexes);
			env->DeleteLocalRef(variantCounts);
			env->DeleteLocalRef(flags);
			env->DeleteLocalRef(visualKeys);
			env->DeleteLocalRef(names);
			env->DeleteLocalRef(unitCosts);
			env->DeleteLocalRef(selectedCosts);
			env->DeleteLocalRef(townName);
			env->DeleteLocalRef(totalCost);
			env->DeleteLocalRef(stringClass);
		}, true);
}

void CAndroidVMHelper::acknowledgeThorAction(std::uint64_t revision, ThorAction action, std::uint64_t submittedRevision)
{
	if(submittedRevision == 0)
		submittedRevision = revision;
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "acknowledgeThorAction", "(JJI)V",
		[revision, submittedRevision, action](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision),
				static_cast<jlong>(submittedRevision),
				static_cast<jint>(action));
		}, true);
}

void CAndroidVMHelper::publishThorHeroes(std::uint64_t revision, const std::vector<ThorHeroEntry> & heroes)
{
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorHeroes", "(J[I[Ljava/lang/String;[I[I[I[J[I)V",
		[revision, &heroes](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			const auto size = static_cast<jsize>(heroes.size());
			jlongArray portraits = env->NewLongArray(size);
			jintArray mana = env->NewIntArray(size * 2);
			jintArray ids = env->NewIntArray(size);
			jintArray movement = env->NewIntArray(size);
			jintArray maximum = env->NewIntArray(size);
			jintArray flags = env->NewIntArray(size);
			jclass stringClass = env->FindClass("java/lang/String");
			jobjectArray names = env->NewObjectArray(size, stringClass, nullptr);
			for(jsize index = 0; index < size; ++index)
			{
				const auto & hero = heroes[index];
				const jlong portrait = static_cast<jlong>(hero.portraitKey);
				const jint points[] = {hero.mana, hero.manaLimit};
				env->SetLongArrayRegion(portraits, index, 1, &portrait);
				env->SetIntArrayRegion(mana, index * 2, 2, points);
				const jint id = hero.id, move = hero.movement, max = hero.maximumMovement;
				const jint state = (hero.selected ? 1 : 0) | (hero.sleeping ? 2 : 0);
				env->SetIntArrayRegion(ids, index, 1, &id);
				env->SetIntArrayRegion(movement, index, 1, &move);
				env->SetIntArrayRegion(maximum, index, 1, &max);
				env->SetIntArrayRegion(flags, index, 1, &state);
				jstring name = env->NewStringUTF(hero.name.c_str());
				env->SetObjectArrayElement(names, index, name);
				env->DeleteLocalRef(name);
			}
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), ids, names, movement, maximum, flags, portraits, mana);
			env->DeleteLocalRef(portraits);
			env->DeleteLocalRef(mana);
			env->DeleteLocalRef(ids);
			env->DeleteLocalRef(names);
			env->DeleteLocalRef(movement);
			env->DeleteLocalRef(maximum);
			env->DeleteLocalRef(flags);
			env->DeleteLocalRef(stringClass);
		}, true);
}

void CAndroidVMHelper::publishThorTowns(std::uint64_t revision, const std::vector<ThorTownEntry> & towns)
{
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorTowns", "(J[I[Ljava/lang/String;[I[Ljava/lang/String;[I)V",
		[revision, &towns](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			const auto size = static_cast<jsize>(towns.size());
			jintArray ids = env->NewIntArray(size);
			jintArray flags = env->NewIntArray(size);
			jclass stringClass = env->FindClass("java/lang/String");
			jobjectArray names = env->NewObjectArray(size, stringClass, nullptr);
			jobjectArray factions = env->NewObjectArray(size, stringClass, nullptr);
			jintArray cards = env->NewIntArray(size * 4);
			for(jsize index = 0; index < size; ++index)
			{
				const auto & town = towns[index];
				const jint id = town.id;
				const jint selected = town.selected ? 1 : 0;
				env->SetIntArrayRegion(ids, index, 1, &id);
				env->SetIntArrayRegion(flags, index, 1, &selected);
				jstring name = env->NewStringUTF(town.name.c_str());
				env->SetObjectArrayElement(names, index, name);
				env->DeleteLocalRef(name);
				jstring faction = env->NewStringUTF(town.faction.c_str());
				env->SetObjectArrayElement(factions, index, faction);
				env->DeleteLocalRef(faction);
				const jint card[] = {town.icon, town.visitingPortrait, town.garrisonPortrait, town.built};
				env->SetIntArrayRegion(cards, index * 4, 4, card);
			}
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), ids, names, flags, factions, cards);
			env->DeleteLocalRef(factions);
			env->DeleteLocalRef(cards);
			env->DeleteLocalRef(ids);
			env->DeleteLocalRef(names);
			env->DeleteLocalRef(flags);
			env->DeleteLocalRef(stringClass);
		}, true);
}

void CAndroidVMHelper::publishThorAdventureMap(std::uint64_t revision, const ThorAdventureMap & map,
	ThorMapViewport viewport, bool includeColors)
{
	// An invalid map is an explicit empty publication, never a partial/clipped raster.
	const bool valid = map.valid();
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorAdventureMap", "(JJIIIIIIII[B[I[I[Ljava/lang/String;Z)V",
		[&](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			jbyteArray colors = nullptr;
			jintArray markers = env->NewIntArray(valid ? static_cast<jsize>(map.markers.size() * 6) : 0);
			if(!markers)
				return;
			if(valid && includeColors)
			{
				colors = env->NewByteArray(static_cast<jsize>(map.rgb->size()));
				if(!colors)
				{
					env->DeleteLocalRef(markers);
					return;
				}
				env->SetByteArrayRegion(colors, 0, static_cast<jsize>(map.rgb->size()),
					reinterpret_cast<const jbyte *>(map.rgb->data()));
			}
			if(valid)
			{
				viewport = clampThorMapViewport(viewport, map.width, map.height);
				for(jsize index = 0; index < static_cast<jsize>(map.markers.size()); ++index)
				{
					const auto & marker = map.markers[index];
					const jint data[] = {marker.action, marker.id, marker.tile.x, marker.tile.y,
						marker.tile.level, marker.selected ? 1 : 0};
					env->SetIntArrayRegion(markers, index * 6, 6, data);
				}
			}
			jclass stringClass = env->FindClass("java/lang/String");
			const auto objectCount = valid ? static_cast<jsize>(map.objects.size()) : 0;
			jintArray objects = env->NewIntArray(objectCount * 5);
			jobjectArray labels = stringClass ? env->NewObjectArray(objectCount, stringClass, nullptr) : nullptr;
			if(!objects || !labels)
			{
				if(colors) env->DeleteLocalRef(colors);
				env->DeleteLocalRef(markers);
				if(objects) env->DeleteLocalRef(objects);
				if(labels) env->DeleteLocalRef(labels);
				if(stringClass) env->DeleteLocalRef(stringClass);
				return;
			}
			for(jsize index = 0; index < objectCount; ++index)
			{
				const auto & object = map.objects[index];
				const jint data[] = {object.id, object.tile.x, object.tile.y, object.tile.level, object.category};
				env->SetIntArrayRegion(objects, index * 5, 5, data);
				std::vector<jchar> utf16;
				for(std::size_t offset = 0; offset < object.label.size();)
				{
					const auto point = TextOperations::getUnicodeCodepoint(object.label.data() + offset, object.label.size() - offset);
					if(point <= 0xffff)
						utf16.push_back(static_cast<jchar>(point));
					else
					{
						utf16.push_back(static_cast<jchar>(0xd800 + ((point - 0x10000) >> 10)));
						utf16.push_back(static_cast<jchar>(0xdc00 + ((point - 0x10000) & 0x3ff)));
					}
					offset += TextOperations::getUnicodeCharacterSize(object.label[offset]);
				}
				jstring label = env->NewString(utf16.data(), static_cast<jsize>(utf16.size()));
				env->SetObjectArrayElement(labels, index, label);
				env->DeleteLocalRef(label);
			}
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision),
				static_cast<jlong>(valid ? map.contentRevision : 0), valid ? map.width : 0, valid ? map.height : 0,
				valid ? map.level : 0, valid ? map.levels : 0,
				valid ? viewport.x : 0, valid ? viewport.y : 0,
				valid ? viewport.width : 0, valid ? viewport.height : 0, colors, markers, objects, labels, static_cast<jboolean>(valid && map.objectsLimited));
			if(colors)
				env->DeleteLocalRef(colors);
			env->DeleteLocalRef(markers);
			env->DeleteLocalRef(objects);
			env->DeleteLocalRef(labels);
			env->DeleteLocalRef(stringClass);
		}, true);
}

void CAndroidVMHelper::publishThorAdventureRoute(std::uint64_t revision,
	const std::optional<ThorAdventureRoute> & route)
{
	const bool valid = route && route->valid();
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorAdventureRoute", "(J[I[I)V",
		[&](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			jintArray header = env->NewIntArray(valid ? 17 : 0);
			jintArray nodes = env->NewIntArray(valid ? static_cast<jsize>(route->nodes.size() * 7) : 0);
			if(header && nodes)
			{
				if(valid)
				{
					const auto & r = *route;
					const jint values[] = {r.heroId, static_cast<int>(r.state), r.flags, r.width, r.height, r.levels,
						r.start.x, r.start.y, r.start.level, r.destination.x, r.destination.y, r.destination.level,
						r.movement, r.limit, r.arrivalTurns, r.arrivalRemains, r.totalNodes};
					env->SetIntArrayRegion(header, 0, 17, values);
					for(jsize i = 0; i < static_cast<jsize>(r.nodes.size()); ++i)
					{
						const auto & node = r.nodes[i];
						const jint data[] = {node.tile.x, node.tile.y, node.tile.level, node.turns,
							node.moveRemains, node.layer, node.action};
						env->SetIntArrayRegion(nodes, i * 7, 7, data);
					}
				}
				env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), header, nodes);
			}
			if(header) env->DeleteLocalRef(header);
			if(nodes) env->DeleteLocalRef(nodes);
		}, true);
}

void CAndroidVMHelper::publishThorHeroMeetingArmies(std::uint64_t revision, const ThorHeroMeetingArmies & armies)
{
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorHeroMeetingArmies",
		"(JII[Ljava/lang/String;[I[I[I[Ljava/lang/String;[II[J[J)V",
		[revision, &armies](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			constexpr auto size = static_cast<jsize>(THOR_HERO_MEETING_ARMY_SIZE);
			jintArray armyIds = env->NewIntArray(2);
			jintArray creatureIds = env->NewIntArray(size * 2);
			jintArray counts = env->NewIntArray(size * 2);
			jintArray flags = env->NewIntArray(size * 2);
			jlongArray visualKeys = env->NewLongArray(size * 2);
			jlongArray heroPortraitKeys = env->NewLongArray(2);
			jclass stringClass = env->FindClass("java/lang/String");
			jobjectArray heroNames = env->NewObjectArray(2, stringClass, nullptr);
			jobjectArray creatureNames = env->NewObjectArray(size * 2, stringClass, nullptr);
			const std::array armyIdValues = {static_cast<jint>(armies.leftArmyId), static_cast<jint>(armies.rightArmyId)};
			env->SetIntArrayRegion(armyIds, 0, 2, armyIdValues.data());
			const std::array heroNameValues = {armies.leftHeroName, armies.rightHeroName};
			const std::array<jlong, 2> heroPortraitKeyValues = {
				static_cast<jlong>(armies.heroPortraitAssetKeys[0]), static_cast<jlong>(armies.heroPortraitAssetKeys[1])};
			std::array<jlong, size * 2> visualKeyValues{};
			for(jsize side = 0; side < 2; ++side)
			{
				jstring name = env->NewStringUTF(heroNameValues[side].c_str());
				env->SetObjectArrayElement(heroNames, side, name);
				env->DeleteLocalRef(name);
				const auto & slots = side == 0 ? armies.leftSlots : armies.rightSlots;
				for(jsize index = 0; index < size; ++index)
				{
					const auto & slot = slots[index];
					const jsize output = side * size + index;
					const jint creatureId = slot.creatureId, count = slot.count, occupied = slot.occupied ? 1 : 0;
					visualKeyValues[static_cast<std::size_t>(output)] = static_cast<jlong>(slot.visualAssetKey);
					env->SetIntArrayRegion(creatureIds, output, 1, &creatureId);
					env->SetIntArrayRegion(counts, output, 1, &count);
					env->SetIntArrayRegion(flags, output, 1, &occupied);
					jstring creatureName = env->NewStringUTF(slot.creatureName.c_str());
					env->SetObjectArrayElement(creatureNames, output, creatureName);
					env->DeleteLocalRef(creatureName);
				}
			}
			env->SetLongArrayRegion(visualKeys, 0, size * 2, visualKeyValues.data());
			env->SetLongArrayRegion(heroPortraitKeys, 0, 2, heroPortraitKeyValues.data());
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), static_cast<jint>(armies.leftHeroId),
				static_cast<jint>(armies.rightHeroId), heroNames, armyIds, creatureIds, counts, creatureNames, flags,
				static_cast<jint>(armies.locallyControllable ? 1 : 0), visualKeys, heroPortraitKeys);
			env->DeleteLocalRef(armyIds);
			env->DeleteLocalRef(creatureIds);
			env->DeleteLocalRef(counts);
			env->DeleteLocalRef(flags);
			env->DeleteLocalRef(heroNames);
			env->DeleteLocalRef(creatureNames);
			env->DeleteLocalRef(visualKeys);
			env->DeleteLocalRef(heroPortraitKeys);
			env->DeleteLocalRef(stringClass);
		}, true);
}

void CAndroidVMHelper::publishThorHeroMeetingArtifacts(std::uint64_t revision, const ThorHeroMeetingArtifacts & artifacts)
{
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorHeroMeetingArtifacts",
		"(JII[Ljava/lang/String;[I[I[Ljava/lang/String;[J)V",
		[revision, &artifacts](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			const auto size = static_cast<jsize>(artifacts.artifactSlots.size());
			jintArray positions = env->NewIntArray(size);
			jintArray flags = env->NewIntArray(size);
			jclass stringClass = env->FindClass("java/lang/String");
			jobjectArray heroNames = env->NewObjectArray(2, stringClass, nullptr);
			jobjectArray names = env->NewObjectArray(size, stringClass, nullptr);
			jlongArray visualKeys = env->NewLongArray(size);
			std::vector<jlong> visualKeyValues(static_cast<std::size_t>(size));
			const std::array heroNameValues = {artifacts.leftHeroName, artifacts.rightHeroName};
			for(jsize side = 0; side < 2; ++side)
			{
				jstring name = env->NewStringUTF(heroNameValues[side].c_str());
				env->SetObjectArrayElement(heroNames, side, name);
				env->DeleteLocalRef(name);
			}
			for(jsize index = 0; index < size; ++index)
			{
				const auto & slot = artifacts.artifactSlots[index];
				const jint position = slot.position;
				visualKeyValues[static_cast<std::size_t>(index)] = static_cast<jlong>(slot.visualAssetKey);
				const jint state = (slot.occupied ? 1 : 0) | (slot.locked ? 2 : 0) | (slot.backpack ? 4 : 0);
				env->SetIntArrayRegion(positions, index, 1, &position);
				env->SetIntArrayRegion(flags, index, 1, &state);
				jstring name = env->NewStringUTF(slot.name.c_str());
				env->SetObjectArrayElement(names, index, name);
				env->DeleteLocalRef(name);
			}
			if(size > 0)
				env->SetLongArrayRegion(visualKeys, 0, size, visualKeyValues.data());
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), static_cast<jint>(artifacts.leftHeroId),
				static_cast<jint>(artifacts.rightHeroId), heroNames, positions, flags, names, visualKeys);
			env->DeleteLocalRef(positions);
			env->DeleteLocalRef(flags);
			env->DeleteLocalRef(heroNames);
			env->DeleteLocalRef(names);
			env->DeleteLocalRef(visualKeys);
			env->DeleteLocalRef(stringClass);
		}, true);
}

void CAndroidVMHelper::publishThorHeroManagement(std::uint64_t revision, const ThorHeroManagement & management)
{
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorHeroManagement",
		"(JILjava/lang/String;Z[I[I[Ljava/lang/String;[J[I[I[Ljava/lang/String;[J)V",
		[revision, &management](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			constexpr auto armySize = static_cast<jsize>(THOR_HERO_MEETING_ARMY_SIZE);
			const auto artifactSize = static_cast<jsize>(management.artifactSlots.size());
			jclass stringClass = env->FindClass("java/lang/String");
			jstring heroName = env->NewStringUTF(management.heroName.c_str());
			jintArray creatureIds = env->NewIntArray(armySize);
			jintArray counts = env->NewIntArray(armySize);
			jobjectArray creatureNames = env->NewObjectArray(armySize, stringClass, nullptr);
			jlongArray creatureVisualKeys = env->NewLongArray(armySize);
			jintArray positions = env->NewIntArray(artifactSize);
			jintArray artifactFlags = env->NewIntArray(artifactSize);
			jobjectArray artifactNames = env->NewObjectArray(artifactSize, stringClass, nullptr);
			jlongArray artifactVisualKeys = env->NewLongArray(artifactSize);
			std::array<jint, THOR_HERO_MEETING_ARMY_SIZE> creatureIdValues{};
			std::array<jint, THOR_HERO_MEETING_ARMY_SIZE> countValues{};
			std::array<jlong, THOR_HERO_MEETING_ARMY_SIZE> creatureVisualValues{};
			std::vector<jint> positionValues(static_cast<std::size_t>(artifactSize));
			std::vector<jint> artifactFlagValues(static_cast<std::size_t>(artifactSize));
			std::vector<jlong> artifactVisualValues(static_cast<std::size_t>(artifactSize));
			for(jsize index = 0; index < armySize; ++index)
			{
				const auto & slot = management.armySlots[index];
				creatureIdValues[index] = slot.creatureId;
				countValues[index] = slot.count;
				creatureVisualValues[index] = static_cast<jlong>(slot.visualAssetKey);
				jstring name = env->NewStringUTF(slot.creatureName.c_str());
				env->SetObjectArrayElement(creatureNames, index, name);
				env->DeleteLocalRef(name);
			}
			for(jsize index = 0; index < artifactSize; ++index)
			{
				const auto & slot = management.artifactSlots[index];
				positionValues[index] = slot.position;
				artifactFlagValues[index] = (slot.occupied ? 1 : 0) | (slot.locked ? 2 : 0) | (slot.backpack ? 4 : 0);
				artifactVisualValues[index] = static_cast<jlong>(slot.visualAssetKey);
				jstring name = env->NewStringUTF(slot.name.c_str());
				env->SetObjectArrayElement(artifactNames, index, name);
				env->DeleteLocalRef(name);
			}
			env->SetIntArrayRegion(creatureIds, 0, armySize, creatureIdValues.data());
			env->SetIntArrayRegion(counts, 0, armySize, countValues.data());
			env->SetLongArrayRegion(creatureVisualKeys, 0, armySize, creatureVisualValues.data());
			env->SetIntArrayRegion(positions, 0, artifactSize, positionValues.data());
			env->SetIntArrayRegion(artifactFlags, 0, artifactSize, artifactFlagValues.data());
			env->SetLongArrayRegion(artifactVisualKeys, 0, artifactSize, artifactVisualValues.data());
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), static_cast<jint>(management.heroId),
				heroName, static_cast<jboolean>(management.locallyControllable), creatureIds, counts, creatureNames,
				creatureVisualKeys, positions, artifactFlags, artifactNames, artifactVisualKeys);
			env->DeleteLocalRef(heroName);
			env->DeleteLocalRef(creatureIds);
			env->DeleteLocalRef(counts);
			env->DeleteLocalRef(creatureNames);
			env->DeleteLocalRef(creatureVisualKeys);
			env->DeleteLocalRef(positions);
			env->DeleteLocalRef(artifactFlags);
			env->DeleteLocalRef(artifactNames);
			env->DeleteLocalRef(artifactVisualKeys);
			env->DeleteLocalRef(stringClass);
		}, true);
}

void CAndroidVMHelper::publishThorTownManagement(std::uint64_t revision, const ThorTownManagement & management)
{
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorTownManagement",
		"(JIIILjava/lang/String;Z[I[I[Ljava/lang/String;[I[I[Ljava/lang/String;II[I)V",
		[revision, &management](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			const auto fill = [env](const auto & slots, jintArray & ids, jintArray & counts, jobjectArray & names)
			{
				constexpr auto size = static_cast<jsize>(THOR_HERO_MEETING_ARMY_SIZE);
				std::array<jint, THOR_HERO_MEETING_ARMY_SIZE> creatureIds{};
				std::array<jint, THOR_HERO_MEETING_ARMY_SIZE> creatureCounts{};
				jclass stringClass = env->FindClass("java/lang/String");
				ids = env->NewIntArray(size);
				counts = env->NewIntArray(size);
				names = env->NewObjectArray(size, stringClass, nullptr);
				for(jsize index = 0; index < size; ++index)
				{
					creatureIds[index] = slots[index].occupied ? slots[index].creatureId : -1;
					creatureCounts[index] = slots[index].occupied ? slots[index].count : 0;
					jstring name = env->NewStringUTF(slots[index].occupied ? slots[index].creatureName.c_str() : "");
					env->SetObjectArrayElement(names, index, name);
					env->DeleteLocalRef(name);
				}
				env->SetIntArrayRegion(ids, 0, size, creatureIds.data());
				env->SetIntArrayRegion(counts, 0, size, creatureCounts.data());
				env->DeleteLocalRef(stringClass);
			};
			jintArray garrisonIds, garrisonCounts, visitingIds, visitingCounts;
			jobjectArray garrisonNames, visitingNames;
			fill(management.garrisonSlots, garrisonIds, garrisonCounts, garrisonNames);
			fill(management.visitingSlots, visitingIds, visitingCounts, visitingNames);
			jintArray resources = env->NewIntArray(management.resources.size());
			env->SetIntArrayRegion(resources, 0, management.resources.size(), management.resources.data());
			jstring heroName = env->NewStringUTF(management.visitingHeroName.c_str());
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), management.townId,
				management.garrisonArmyId, management.visitingHeroId, heroName,
				static_cast<jboolean>(management.locallyControllable), garrisonIds, garrisonCounts, garrisonNames,
				visitingIds, visitingCounts, visitingNames, management.icon, management.faction, resources);
			env->DeleteLocalRef(resources);
			env->DeleteLocalRef(heroName);
			env->DeleteLocalRef(garrisonIds);
			env->DeleteLocalRef(garrisonCounts);
			env->DeleteLocalRef(garrisonNames);
			env->DeleteLocalRef(visitingIds);
			env->DeleteLocalRef(visitingCounts);
			env->DeleteLocalRef(visitingNames);
		}, true);
}

bool CAndroidVMHelper::hasThorVisualAsset(std::uint64_t key)
{
	bool cached = false;
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "hasThorVisualAsset", "(J)Z",
		[key, &cached](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			cached = env->CallStaticBooleanMethod(cls, methodId, static_cast<jlong>(key)) == JNI_TRUE;
		}, true);
	return cached;
}

void CAndroidVMHelper::publishThorVisualAsset(std::uint64_t revision, const ThorVisualAssetPayload & payload)
{
	if(!isThorVisualAssetPayloadValid(payload))
		return;
	callCustomMethod(NATIVE_METHODS_DEFAULT_CLASS, "publishThorVisualAsset", "(JJII[B)V",
		[revision, &payload](JNIEnv * env, jclass cls, jmethodID methodId)
		{
			const auto size = static_cast<jsize>(payload.pngBytes.size());
			jbyteArray bytes = env->NewByteArray(size);
			if(size > 0)
				env->SetByteArrayRegion(bytes, 0, size, reinterpret_cast<const jbyte *>(payload.pngBytes.data()));
			env->CallStaticVoidMethod(cls, methodId, static_cast<jlong>(revision), static_cast<jlong>(payload.key),
				static_cast<jint>(payload.width), static_cast<jint>(payload.height), bytes);
			env->DeleteLocalRef(bytes);
		}, true);
}

jclass CAndroidVMHelper::findClass(const std::string & name, bool classloaded)
{
	if(alwaysUseLoadedClass || classloaded)
	{
		return findClassloadedClass(name);
	}
	return get()->FindClass(name.c_str());
}

void CAndroidVMHelper::initClassloader(void * baseEnv)
{
	CAndroidVMHelper::cacheVM(static_cast<JNIEnv *>(baseEnv));
	CAndroidVMHelper envHelper;
	auto env = envHelper.get();
	auto anyVCMIClass = env->FindClass(CAndroidVMHelper::NATIVE_METHODS_DEFAULT_CLASS);
	jclass classClass = env->GetObjectClass(anyVCMIClass);
	auto classLoaderClass = env->FindClass("java/lang/ClassLoader");
	auto getClassLoaderMethod = env->GetMethodID(classClass, "getClassLoader", "()Ljava/lang/ClassLoader;");
	vcmiClassLoader = (jclass) env->NewGlobalRef(env->CallObjectMethod(anyVCMIClass, getClassLoaderMethod));
	vcmiFindClassMethod = env->GetMethodID(classLoaderClass, "findClass", "(Ljava/lang/String;)Ljava/lang/Class;");
}
#endif
