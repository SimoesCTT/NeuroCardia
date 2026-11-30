# WFDB raw-channel checksum audit — eight supplied records

The two-channel format-212 decoding was independently checked against the initial-value and checksum fields in each supplied WFDB header. For each channel, the first decoded ADC sample and signed 16-bit sum over all 650,000 samples match the header. This validates raw ADC channel demultiplexing for these eight records; it does not validate all possible WFDB formats or all 48 MIT-BIH records.

- 101: channel 0 MLII: initial 955 expected 955; checksum 29832 expected 29832; PASS | channel 1 V1: initial 992 expected 992; checksum 19589 expected 19589; PASS
- 102: channel 0 V5: initial 984 expected 984; checksum -28574 expected -28574; PASS | channel 1 V2: initial 1025 expected 1025; checksum 13743 expected 13743; PASS
- 113: channel 0 MLII: initial 932 expected 932; checksum -32352 expected -32352; PASS | channel 1 V1: initial 1050 expected 1050; checksum 24178 expected 24178; PASS
- 121: channel 0 MLII: initial 849 expected 849; checksum 6097 expected 6097; PASS | channel 1 V1: initial 894 expected 894; checksum 6929 expected 6929; PASS
- 122: channel 0 MLII: initial 868 expected 868; checksum -14865 expected -14865; PASS | channel 1 V1: initial 877 expected 877; checksum 19763 expected 19763; PASS
- 123: channel 0 MLII: initial 863 expected 863; checksum 22856 expected 22856; PASS | channel 1 V5: initial 933 expected 933; checksum -30643 expected -30643; PASS
- 228: channel 0 MLII: initial 993 expected 993; checksum -22386 expected -22386; PASS | channel 1 V1: initial 1005 expected 1005; checksum -28691 expected -28691; PASS
- 231: channel 0 MLII: initial 984 expected 984; checksum 31762 expected 31762; PASS | channel 1 V1: initial 1039 expected 1039; checksum -12178 expected -12178; PASS
