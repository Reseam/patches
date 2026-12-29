// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.notifications

import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patches.facebook.core.IMMUTABLE_LIST

internal const val PREDICATE = "com.google.common.base.Predicate"

internal val toolbar = method("toolbar") { strings("notification-settings-button", "notification-luna-button") }

// The flag of Facebook's own Mark all as read button; its id changes with every release.
internal val markAllShown = toolbar.point { literal(36317676519304185L) }.next { invokeInterface { params(Type.Long); returns(Type.Boolean) } }.next { resultOf() }

internal val setButtons = toolbar.point { invokeVirtual { params(IMMUTABLE_LIST); returns(Type.Void) } }.callee("setButtons")

// A button is filled in label, tag, icon, listener, then wrapped.
private val buttonLabelSet = toolbar.point { string("notification-settings-button") }.next { opcode(Opcode.IPUT_OBJECT); field { type(Type.String) } }

internal val buttonLabel = buttonLabelSet.field("buttonLabel")

private val buttonTagSet = buttonLabelSet.next { opcode(Opcode.IPUT_OBJECT); field { type(Type.String) } }

internal val buttonTag = buttonTagSet.field("buttonTag")

private val iconMade = buttonTagSet.next { invokeDirect { name("<init>"); paramCount(1) } }

internal val iconInit = iconMade.callee("iconInit")

internal val buttonIcon = iconMade.next { opcode(Opcode.IPUT_OBJECT) }.field("buttonIcon")

internal val buttonInit = iconMade.next { invokeDirect { name("<init>"); paramCount(1) } }.callee("buttonInit")

internal val iconEnum = klass("iconEnum") { enumConstants("ENVELOPE_OPEN", "TRASH", "CHECKMARK_CIRCLE_MESSENGER") }

internal val markAll = method("markAll") { strings("MAAR_CLICK") }

private val rowsRead = markAll.point { invokeInterface { params(); returns(IMMUTABLE_LIST) } }

internal val readRows = rowsRead.callee("readRows")

internal val listLookup = rowsRead.previous { invokeStatic { returns(Type.Object); paramCount(2) } }

internal val dropRows = method("dropRows") { inClass(klass(readRows.owner)); params(PREDICATE, Type.String) }

// The newer tab keeps its notifications in a list whose removal does nothing.
internal val removableList = klass("removableList") { strings("BaseNotificationsConnectionControllerSyncManager.fetchNotifications") }

internal val optionRequest = method("optionRequest") { strings("NotifOptionActionMutation") }

// A tap on an option in a row's menu.
private val optionTapped = method("optionTapped") { inClass(klass(optionRequest.owner)); strings("OPEN_IN_DEBUG_VIEWER") }

internal val optionAction = optionTapped.point { invokeInterface { params() } }.callee("optionAction")

internal val actionName = optionTapped.point { invokeVirtual { params(); returns(Type.String) } }.callee("actionName")

internal val readString = optionTapped.point { invokeVirtual { params(Type.Int); returns(Type.String) } }.callee("readString")

internal val sendOption = optionTapped.point { string("HIDE") }.next { invokeStatic { paramCount(6); returns(Type.Void) } }.callee("sendOption")

internal val rowId = sendOption.point { invokeInterface { params(); returns(Type.String) } }.callee("rowId")

private val optionSets = method("optionSets") { strings("NotificationOptionSetsConnection") }

private val optionsRead = optionSets.point { invokeVirtual { params(); returns(IMMUTABLE_LIST) } }

internal val readOptions = optionsRead.callee("readOptions")

internal val optionSet = optionsRead.previous { invokeVirtual { params(); returns(readOptions.owner) } }.callee("optionSet")

internal val readOptionSets = optionSets.point { invokeVirtual { params(); returns(IMMUTABLE_LIST) }; where { methodRef?.definingClass != readOptions.owner } }.callee("readOptionSets")
