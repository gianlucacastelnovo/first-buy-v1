package com.crypto.bot;

public class Counter {
    public int spike;
    public int dump;
    public long delta=0;
    public long timeReset=System.currentTimeMillis();//per resettare andamento
    public long left=0;//per resettare andamento
	public long getLeft() {
		return left;
	}
	public void setLeft(long left) {
		this.left = left;
	}
	public long getTimeReset() {
		return timeReset;
	}
	public void setTimeReset(long timeReset) {
		this.timeReset = timeReset;
	}
	public long getDelta() {
		return delta;
	}
	public void setDelta(long delta) {
		this.delta = delta;
	}
	public int getSpike() {
		return spike;
	}
	public void setSpike(int spike) {
		this.spike = spike;
	}
	public int getDump() {
		return dump;
	}
	public void setDump(int dump) {
		this.dump = dump;
	}
}
