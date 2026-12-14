// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.i18n

import com.mrniu.truckluck.content.Page
import com.mrniu.truckluck.core.Difficulty
import com.mrniu.truckluck.core.Mode
import com.mrniu.truckluck.core.Options
import com.mrniu.truckluck.core.Outcome
import com.mrniu.truckluck.core.Rider
import com.mrniu.truckluck.core.Road
import com.mrniu.truckluck.core.Vehicle

internal class Strings(private val zh: Boolean) {
    private fun local(cn: String, en: String) = if (zh) cn else en

    val title = local("大运临头", "TruckLuck")
    val start = local("开局", "Play")
    val again = local("再来一局", "Retry")
    val back = local("返回", "Back")
    val exit = local("退出", "Exit")
    val pause = local("暂停", "Pause")
    val resume = local("继续", "Resume")
    val restart = local("重新开始", "Restart")
    val nextLevel = local("下一关", "Next level")
    val score = local("得分", "Score")
    val best = local("最高分", "Best")
    val flight = local("起飞了！", "Airborne!")
    val distance = local("距离", "Range")
    val height = local("高度", "Height")
    val games = local("总局数", "Games")
    val dodged = local("躲过车辆", "Dodged")
    val combo = local("擦肩连击", "Close calls")
    val wins = local("对战胜场", "Wins")
    val farthest = local("最远飞行", "Longest")
    val sound = local("音效", "Sound")
    val haptics = local("振动", "Haptics")
    val anime = local("二次元", "Anime")
    val realistic = local("写实", "Realistic")
    val gentle = local("减弱腾空", "Gentle flight")
    val level = local("关卡", "Level")
    val now = local("来车", "Now")
    val next = local("随后", "Next")
    val turn = local("变道", "Turn")
    val onDevice = local("仅保存在此设备", "Saved on this device")
    val difficulty = local("难度", "Pace")
    val host = local("创建房间", "Host")
    val join = local("加入房间", "Join")
    val address = local("房主地址", "Host IP")
    val pin = local("房间码", "PIN")
    val waiting = local("等待对手加入，连接后自动开始", "Waiting for a player. Starts on connection.")
    val connecting = local("连接中…", "Connecting…")
    val invalid = local("输入有误", "Invalid")
    val failed = local("连接中断，请检查网络、版本和房间码", "Disconnected. Check network, version and PIN.")
    val lanOnly = local("仅限可信局域网，本局操作明文传输", "Trusted LAN only. Match inputs are unencrypted.")
    val loopback = local("没有局域网地址，仅可本机连接", "No LAN address. Local connections only.")
    fun lane(n: Int) = if (zh) listOf("左", "中", "右")[n + 1] else listOf("Left", "Center", "Right")[n + 1]
    val selectMode = local("选择玩法", "Choose a mode")
    val redLanes = local("红色为来车道，黄线是你", "Red means traffic. Gold marks your lane.")
    val opponent = local("对手", "Rival")

    fun toggle(value: Boolean) = if (value) local("开", "On") else local("关", "Off")

    fun page(value: Page) = when (value) {
        Page.HOME -> title
        Page.MODES -> local("模式", "Mode")
        Page.ROAD -> local("路段", "Road")
        Page.GARAGE -> local("车型", "Vehicle")
        Page.RIDER -> local("角色", "Rider")
        Page.SETTINGS -> local("设置", "Settings")
        Page.HISTORY -> local("成绩", "Records")
        Page.ROOM -> local("双人房间", "LAN room")
    }

    fun mode(value: Mode) = when (value) {
        Mode.ENDLESS -> local("无尽", "Endless")
        Mode.COURSE -> local("闯关", "Stages")
        Mode.TIMED -> local("限时", "Timed")
        Mode.EXTREME -> local("极限", "Extreme")
        Mode.LUCK -> local("大运", "Launch")
        Mode.DUEL -> local("双人", "Duel")
    }

    fun rules(o: Options) = when (o.mode) {
        Mode.ENDLESS -> local("躲过来车，最后 0.35 秒闪避可连击", "Dodge in the last 0.35 s to chain bonuses")
        Mode.COURSE -> local("按固定车流闯过三关", "Clear three fixed courses")
        Mode.TIMED -> local("60 秒抢分，撞车扣 2 分后继续", "60 s run. Crash, lose 2 points and restart")
        Mode.EXTREME -> local("高速来车，无车道提示", "Full speed without lane hints")
        Mode.LUCK -> local("八波内选车撞飞，飞得越远分越高", "Pick a hit in 8 waves. Fly further to score")
        Mode.DUEL -> local("同一局域网对战，最后生还者胜", "Last one standing wins on the same LAN")
    }

    fun pace(value: Difficulty) = when (value) {
        Difficulty.EASY -> local("轻松", "Easy")
        Difficulty.NORMAL -> local("标准", "Normal")
        Difficulty.HARD -> local("困难", "Hard")
    }

    fun road(value: Road) = when (value) {
        Road.NATIONAL -> local("国道", "Highway")
        Road.EXPRESS -> local("高速", "Freeway")
        Road.TUNNEL -> local("隧道", "Tunnel")
        Road.NIGHT -> local("夜路", "Night")
        Road.ALPINE -> local("雪山", "Alps")
        Road.DUNES -> local("沙漠", "Desert")
        Road.SHANGHAI -> local("上海", "Shanghai")
        Road.MOON -> local("月球", "Moon")
        Road.PACIFIC -> local("太平洋", "Pacific")
        Road.AURORA -> local("极光湾", "Aurora")
    }

    fun rider(value: Rider) = when (value) {
        Rider.COURIER -> local("快递员", "Courier")
        Rider.RACER -> local("赛车手", "Racer")
        Rider.ASTRONAUT -> local("航天员", "Astronaut")
        Rider.DEEPSEEK -> "DeepSeek"
        Rider.GPT -> "GPT"
        Rider.CLAUDE -> "Claude"
        Rider.PEACH -> local("桃桃螈", "Peach")
        Rider.GUGU -> local("咕咕嘎嘎", "Gugu")
        Rider.PILOT -> local("飞行员", "Pilot")
        Rider.GUIDE -> local("向导", "Guide")
    }

    fun vehicle(value: Vehicle?) = when (value) {
        null -> local("混合", "Mixed")
        Vehicle.CAR -> local("轿车", "Car")
        Vehicle.VAN -> local("面包车", "Van")
        Vehicle.TRUCK -> local("重卡", "Truck")
        Vehicle.WIDE -> local("超宽车", "Wide")
        Vehicle.JIEFANG -> local("解放", "Jiefang")
        Vehicle.DONGFENG -> local("东风", "Dongfeng")
        Vehicle.TESLA -> local("特斯拉", "Tesla")
        Vehicle.XIAOMI -> local("小米", "Xiaomi")
    }

    fun details(value: Vehicle?) = when (value) {
        null -> local("多种车速和占道组合", "All speeds and lane patterns")
        Vehicle.CAR -> local("车速最快，撞飞距离短", "Fastest, light impact")
        Vehicle.VAN -> local("车速较快，撞飞距离中等", "Quick, medium impact")
        Vehicle.TRUCK -> local("标准车速，撞飞距离远", "Standard speed, heavy impact")
        Vehicle.WIDE -> local("速度较慢，占两条车道", "Slow, blocks two lanes")
        Vehicle.JIEFANG -> local("平头重卡 · 长距撞飞", "Cab-over truck · heavy impact")
        Vehicle.DONGFENG -> local("长途重卡 · 长距撞飞", "Long-haul truck · heavy impact")
        Vehicle.TESLA -> local("电动轿车 · 高速逼近", "Electric sedan · fast approach")
        Vehicle.XIAOMI -> local("电动轿跑 · 高速逼近", "Electric fastback · fast approach")
    }

    fun result(value: Outcome?) = when (value) {
        Outcome.CLEAR -> local("过关！", "Stage clear!")
        Outcome.TIME_UP -> local("时间到", "Time’s up")
        Outcome.LAUNCHED -> local("大运临头！", "Liftoff!")
        Outcome.MISSED -> local("错过大运", "Missed all eight")
        Outcome.WON -> local("胜利！", "You win!")
        Outcome.LOST -> local("落败", "You lose")
        Outcome.DRAW -> local("平局", "Draw")
        else -> flight
    }
}
