#include "wavetable.h"
#include "wavetable_data.h"

#include <cmath>
#include <cstring>

namespace pv8 {
namespace {
constexpr double kTwoPi = 6.28318530717958647692; // avoid relying on M_PI being defined
}

void Wavetable::fillFromHarmonics(const float* weights, int nHarmonics) {
    // Additive synthesis of one period:
    //   sample[k] = Σ_{h=0..n-1} w[h] · sin(2π·(h+1)·k / N)
    for (int k = 0; k < kTableSize; ++k) {
        double acc = 0.0;
        for (int h = 0; h < nHarmonics; ++h) {
            const float w = weights[h];
            if (w == 0.0f) continue;
            const double harmonic = static_cast<double>(h + 1);
            acc += static_cast<double>(w) * std::sin(kTwoPi * harmonic * k / kTableSize);
        }
        samples[k] = static_cast<float>(acc);
    }
    samples[kTableSize] = samples[0]; // wrap copy for clean interpolation at the seam
}

void WavetableBank::init() {
    // 0..3: real recordings (wavetable_data.h, generated from samples/ by gen_wavetables.py).
    std::memcpy(tables_[0].samples.data(), kSampleWavetable0, sizeof(tables_[0].samples));
    std::memcpy(tables_[1].samples.data(), kSampleWavetable1, sizeof(tables_[1].samples));
    std::memcpy(tables_[2].samples.data(), kSampleWavetable2, sizeof(tables_[2].samples));
    std::memcpy(tables_[3].samples.data(), kSampleWavetable3, sizeof(tables_[3].samples));
    // 4: synthesized - 2nd..8th harmonics, weights 0.4 -> 0.1 linear
    {
        float w[8] = {0.0f}; // index 0 (fundamental) suppressed
        for (int h = 2; h <= 8; ++h) {
            const float frac = static_cast<float>(h - 2) / 6.0f; // 0..1 across 7 steps
            w[h - 1] = 0.4f - frac * (0.4f - 0.1f);
        }
        tables_[4].fillFromHarmonics(w, 8);
    }
}

float WavetableOsc::process(const Wavetable& table) {
    // One-pole smoothing toward the target frequency: kills zipper noise when speed
    // changes or when the preset (and thus the base-frequency formula) switches.
    smoothFreq_ += (targetFreq_ - smoothFreq_) * 0.05f;
    phaseInc_ = smoothFreq_ * static_cast<float>(kTableSize) / sampleRate_;
    if (phaseInc_ < 0.0f) phaseInc_ = 0.0f;

    const int i0 = static_cast<int>(phase_);
    const float frac = phase_ - static_cast<float>(i0);
    const float s = table.samples[i0] + frac * (table.samples[i0 + 1] - table.samples[i0]);

    phase_ += phaseInc_;
    if (phase_ >= static_cast<float>(kTableSize)) phase_ -= static_cast<float>(kTableSize);
    return s;
}

} // namespace pv8
