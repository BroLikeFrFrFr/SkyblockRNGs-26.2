package com.brolikefrfr.skyblockrngs.client.animation;

import java.util.ArrayList;
import java.util.List;

import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;

/** A list of previews with pause, skip, previous and restart. */
public final class TestRun {
	/** @param style replaces the normal style, or null */
	public record Entry(Drop drop, Values style) {
	}

	private final List<Entry> entries = new ArrayList<>();
	private int index;
	private boolean paused;

	public void start(List<Drop> drops) {
		stop();
		drops.forEach(d -> entries.add(new Entry(d, null)));
	}

	void single(Drop drop) {
		single(drop, null);
	}

	void single(Drop drop, Values style) {
		stop();
		entries.add(new Entry(drop, style));
	}

	Entry next() {
		return paused || index >= entries.size() ? null : entries.get(index);
	}

	void finished() {
		index++;

		if (index >= entries.size()) {
			entries.clear();
			index = 0;
		}
	}

	/** A real drop arrived: the preview is shown again afterwards. */
	void interrupted() {
	}

	public boolean running() {
		return !entries.isEmpty();
	}

	public boolean paused() {
		return paused;
	}

	public int size() {
		return entries.size();
	}

	public int position() {
		return index + 1;
	}

	public void pause() {
		paused = running();
	}

	public void resume() {
		paused = false;
	}

	public void stop() {
		entries.clear();
		index = 0;
		paused = false;
		AnimationQueue queue = AnimationQueue.INSTANCE;

		if (queue != null) {
			queue.endPreview();
		}
	}

	public void skip() {
		move(index + 1);
	}

	public void previous() {
		move(Math.max(0, index - 1));
	}

	public void restart() {
		move(0);
	}

	private void move(int to) {
		if (!running()) {
			return;
		}

		index = to;
		paused = false;
		AnimationQueue.INSTANCE.endPreview();

		if (index >= entries.size()) {
			index = entries.size() - 1;
			finished();
		}
	}
}
