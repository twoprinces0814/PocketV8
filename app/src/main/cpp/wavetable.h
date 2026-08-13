#pragma once

#include <array>
#include <cstdint>

namespace pv8 {

constexpr int kNumPresets = 5;   // V8 / supercar / tractor / robot / nurburgring
constexpr int kTableSize  = 2048; // samples in one wavetable period

/**
 * A single-period wavetable holding the *shape* of one engine timbre. Pitch is not
 * baked in — the oscillator reads it faster/slower based on the live speed, so the
 * same table works across the whole 0..20 m/s range.
 */
struct Wavetable {
    // kTableSize + 1: the last slot duplicates sample[0] so linear interpolation is
    // seamless right at the wrap point.
    std::array<float, kTableSize + 1> samples{};

    // Build the period from harmonic weights: index 0 == fundamental (1st harmonic).
    // Zero weights are skipped so sparse spectra (e.g. supercar) stay clean.
    void fillFromHarmonics(const float* weights, int nHarmonics);
};

/** All 5 preset timbres, precomputed once at engine startup. */
class WavetableBank {
public:
    void init();
    const Wavetable& get(int presetId) const { return tables_[presetId]; }
private:
    std::array<Wavetable, kNumPresets> tables_{};
};

/** Wavetable oscillator with linear interpolation and one-pole pitch smoothing. */
class WavetableOsc {
public:
    void setSampleRate(float sr) { sampleRate_ = sr; }
    void setFrequency(float freqHz) { targetFreq_ = freqHz; } // smoothed in process()
    float process(const Wavetable& table);
    void reset() { phase_ = 0.0f; }
private:
    float sampleRate_  = 48000.0f;
    float phase_       = 0.0f;   // [0, kTableSize)
    float targetFreq_  = 0.0f;
    float smoothFreq_  = 0.0f;
    float phaseInc_    = 0.0f;
};

} // namespace pv8
