export interface Sx2Parameter {
  par: number;
  name: string;
  min?: number;
  max?: number;
  standard?: number;
  readOnly?: boolean;
  hint?: string;
}

/**
 * SX2 parameters of the Doehler & Haass vehicle decoders, taken from chapter 14.2.1 of the manual of the
 * DH05C, DH10C and DH16A. Not every decoder supports every parameter.
 * <p>
 * Differs from that manual for par166 to par168: it states 0-250 and 0-127, but they are sums of conditions like
 * par161 to par165 with a maximum of 161, as in the manual of the D&H sound decoders.
 */
export const SX2_PARAMETERS: readonly Sx2Parameter[] = [
  {par: 1, name: 'Address, units and tens', min: 0, max: 99, standard: 1},
  {par: 2, name: 'Address, thousands and hundreds', min: 0, max: 99, standard: 10},
  {par: 3, name: 'SX1 address', min: 0, max: 255, standard: 112, hint: 'above 111 = inactive'},
  {par: 4, name: 'SX1 address of 1st additional channel (F1-F8)', min: 0, max: 255, standard: 1},
  {par: 5, name: 'SX1 address of 2nd additional channel (F9-F16)', min: 0, max: 255, standard: 0},
  {par: 6, name: 'Locomotive number output', min: 0, max: 1, standard: 0, hint: '1 = enabled'},
  {
    par: 7,
    name: 'Mode of additional channels',
    min: 0,
    max: 1,
    standard: 0,
    hint: '0 = relative to par003, 1 = absolute'
  },
  {par: 11, name: 'Acceleration time', min: 0, max: 255, standard: 3, hint: 'seconds from stop to top speed'},
  {par: 12, name: 'Braking time', min: 0, max: 255, standard: 3, hint: 'seconds from top speed to stop'},
  {par: 13, name: 'Back-EMF reference at top speed', min: 0, max: 127, standard: 92},
  {par: 14, name: 'Back-EMF offset at speed step 1', min: 0, max: 15, standard: 0},
  {par: 15, name: 'Slow speed', min: 0, max: 127, standard: 63, hint: 'see par091'},
  {par: 16, name: 'Start delay / stop duration', min: 0, max: 250, standard: 0, hint: 'see par021'},
  {par: 17, name: 'Speed reduction in analog mode', min: 0, max: 127, standard: 15, hint: '0 = little … 31 = strong'},
  {par: 18, name: 'Shunting: back-EMF reference', min: 0, max: 127, standard: 63},
  {par: 19, name: 'Shunting: delay time', min: 0, max: 255, standard: 1, hint: 'like par011'},
  {
    par: 21,
    name: 'Settings: braking sections, shuttle mode',
    min: 0,
    max: 15,
    standard: 0,
    hint: '1 = two-part SX stop section, 2 = minimum speed step for braking ramp, 4/8/12 = shuttle mode'
  },
  {
    par: 24,
    name: 'Switch off functions for front light',
    min: 0,
    max: 255,
    standard: 0,
    hint: 'bit 0 = F1 … bit 7 = F8'
  },
  {
    par: 25,
    name: 'Switch off functions for rear light',
    min: 0,
    max: 255,
    standard: 0,
    hint: 'bit 0 = F1 … bit 7 = F8'
  },
  {par: 26, name: 'Switch off functions for AUX1', min: 0, max: 255, standard: 0, hint: 'bit 0 = F1 … bit 7 = F8'},
  {par: 27, name: 'Switch off functions for AUX2', min: 0, max: 255, standard: 0, hint: 'bit 0 = F1 … bit 7 = F8'},
  {par: 28, name: 'Analog mode F1-F8', min: 0, max: 255, standard: 1, hint: 'bit 0 = F1 … bit 7 = F8'},
  {
    par: 29,
    name: 'Analog mode F0, F9-F12',
    min: 0,
    max: 63,
    standard: 3,
    hint: '1 = F0 forward, 2 = F0 reverse, 4 = F9, 8 = F10, 16 = F11, 32 = F12'
  },
  {par: 31, name: 'Swap rail connection', min: 0, max: 1, standard: 0},
  {par: 32, name: 'Swap motor connection', min: 0, max: 1, standard: 0},
  {par: 33, name: 'Swap light connection', min: 0, max: 1, standard: 0},
  {
    par: 43,
    name: 'Settings: restart, analog light, GPIO',
    min: 0,
    max: 63,
    standard: 0,
    hint: '2 = start at once after power loss, 4 = light in analog mode, 8/16 = GPIO braking, 32 = no short-time data storage'
  },
  {par: 45, name: 'Function of AUX7', min: 0, max: 29, standard: 10, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 46, name: 'Conditions for AUX7', min: 0, max: 161, standard: 0, hint: 'sum of conditions, see par161'},
  {par: 47, name: 'Function of AUX8', min: 0, max: 29, standard: 11, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 48, name: 'Conditions for AUX8', min: 0, max: 161, standard: 0, hint: 'sum of conditions, see par161'},
  {
    par: 51,
    name: 'Back-EMF characteristic curve',
    min: 0,
    max: 7,
    standard: 5,
    hint: '0 = linear … 7 = strongly curved'
  },
  {
    par: 52,
    name: 'Control variant',
    min: 0,
    max: 3,
    standard: 2,
    hint: '0 = par056 ff., 1 = hard, 2 = soft, 3 = very soft'
  },
  {par: 53, name: 'Pulse width', min: 0, max: 3, standard: 1, hint: '0 = 1 ms, 1 = 2 ms, 2 = 4 ms, 3 = 8 ms'},
  {
    par: 54,
    name: 'Motor frequency',
    min: 0,
    max: 15,
    standard: 1,
    hint: '1 = 16 kHz, 2 = low frequency, 4 = limit proportional part, 8 = no short circuit protection'
  },
  {par: 55, name: 'Speed step in braking sections', min: 0, max: 127, standard: 12, hint: 'see par021'},
  {par: 56, name: 'Motor control: proportional part', min: 0, max: 7, standard: 3, hint: 'only with par052 = 0'},
  {par: 57, name: 'Motor control: integral part', min: 0, max: 3, standard: 3, hint: 'only with par052 = 0'},
  {par: 58, name: 'Motor control: measuring time', min: 0, max: 3, standard: 1, hint: 'only with par052 = 0'},
  {par: 59, name: 'Motor control: pulse width', min: 0, max: 7, standard: 3, hint: 'only with par052 = 0'},
  {
    par: 61,
    name: 'Mapping F0 forward',
    min: 0,
    max: 255,
    standard: 1,
    hint: 'function mapping, see appendix 1 of the manual'
  },
  {
    par: 62,
    name: 'Mapping F0 reverse',
    min: 0,
    max: 255,
    standard: 2,
    hint: 'function mapping, see appendix 1 of the manual'
  },
  {
    par: 63,
    name: 'Mapping F1',
    min: 0,
    max: 255,
    standard: 4,
    hint: 'also sets par075; function mapping, see appendix 1 of the manual'
  },
  {
    par: 64,
    name: 'Mapping F2',
    min: 0,
    max: 255,
    standard: 8,
    hint: 'also sets par085; function mapping, see appendix 1 of the manual'
  },
  {par: 65, name: 'Mapping F3', min: 0, max: 255, standard: 16, hint: 'function mapping, see appendix 1 of the manual'},
  {
    par: 66,
    name: 'Mapping F4',
    min: 0,
    max: 255,
    standard: 128,
    hint: 'function mapping, see appendix 1 of the manual'
  },
  {par: 67, name: 'Mapping F5', min: 0, max: 255, standard: 32, hint: 'function mapping, see appendix 1 of the manual'},
  {par: 68, name: 'Mapping F6', min: 0, max: 255, standard: 0, hint: 'function mapping, see appendix 1 of the manual'},
  {par: 69, name: 'Mapping F7', min: 0, max: 255, standard: 0, hint: 'function mapping, see appendix 1 of the manual'},
  {par: 70, name: 'Mapping F8', min: 0, max: 255, standard: 64, hint: 'function mapping, see appendix 1 of the manual'},
  {par: 71, name: 'Mapping F9', min: 0, max: 255, standard: 0, hint: 'function mapping, see appendix 1 of the manual'},
  {par: 72, name: 'Mapping F10', min: 0, max: 255, standard: 0, hint: 'function mapping, see appendix 1 of the manual'},
  {par: 73, name: 'Mapping F11', min: 0, max: 255, standard: 0, hint: 'function mapping, see appendix 1 of the manual'},
  {par: 74, name: 'Mapping F12', min: 0, max: 255, standard: 0, hint: 'function mapping, see appendix 1 of the manual'},
  {
    par: 75,
    name: 'Mapping F1 reverse',
    min: 0,
    max: 255,
    standard: 4,
    hint: 'if different from par063, write par063 first'
  },
  {par: 76, name: 'Switch off timer AUX1', min: 0, max: 250, standard: 0, hint: 'x 100 ms, 0 = off'},
  {par: 77, name: 'Switch off timer AUX2', min: 0, max: 250, standard: 0, hint: 'x 100 ms, 0 = off'},
  {par: 78, name: 'Switch off timer AUX3', min: 0, max: 250, standard: 0, hint: 'x 100 ms, 0 = off'},
  {par: 79, name: 'Switch off timer AUX4', min: 0, max: 250, standard: 0, hint: 'x 100 ms, 0 = off'},
  {par: 81, name: 'Dimming front/rear light', min: 0, max: 31, standard: 31},
  {par: 82, name: 'Dimming low beam', min: 0, max: 31, standard: 15, hint: 'see par089'},
  {par: 83, name: 'Dimming AUX1', min: 0, max: 31, standard: 31},
  {par: 84, name: 'Dimming AUX2', min: 0, max: 31, standard: 31},
  {
    par: 85,
    name: 'Mapping F2 reverse',
    min: 0,
    max: 255,
    standard: 8,
    hint: 'if different from par064, write par064 first'
  },
  {
    par: 86,
    name: 'Front+rear light on / AUX1+AUX2 off',
    min: 0,
    max: 255,
    standard: 0,
    hint: 'bit 0 = F1 … bit 7 = F8, only with F0 on'
  },
  {
    par: 87,
    name: 'AUX1+AUX2 on / front+rear light off',
    min: 0,
    max: 255,
    standard: 0,
    hint: 'bit 0 = F1 … bit 7 = F8, only with F0 off'
  },
  {
    par: 88,
    name: 'Settings: outputs, energy saving, SUSI',
    min: 0,
    max: 127,
    standard: 0,
    hint: 'bit values 1…64, see manual; 16 = extended function mapping'
  },
  {
    par: 89,
    name: 'Dim mask for low beam',
    min: 0,
    max: 15,
    standard: 3,
    hint: '1 = front, 2 = rear, 4 = AUX1, 8 = AUX2, 16…128 = AUX3…AUX6'
  },
  {
    par: 91,
    name: 'Braking settings',
    min: 0,
    max: 243,
    standard: 64,
    hint: '1/2 = asymmetry normal/inverse, 16/32 = negative/positive voltage, 64/128 = SX brake diode normal/inverse'
  },
  {par: 92, name: 'Asymmetry threshold', min: 0, max: 15, standard: 6, hint: 'see par091'},
  {
    par: 93,
    name: 'Forward trim',
    min: 0,
    max: 255,
    standard: 0,
    hint: '0 = off, below 128 = slower, above 128 = faster'
  },
  {par: 94, name: 'Reverse trim', min: 0, max: 255, standard: 0, hint: 'like par093'},
  {par: 95, name: 'Start delay functions', min: 0, max: 255, standard: 0, hint: 'bit 0 = F1 … bit 7 = F8'},
  {
    par: 96,
    name: 'Braking ramp forward and reverse',
    min: 0,
    max: 255,
    standard: 0,
    hint: 'braking time in seconds x 8, 0 = off'
  },
  {par: 97, name: 'Braking ramp reverse', min: 0, max: 255, standard: 0, hint: '0 = value of par096'},
  {par: 98, name: 'User identification 1', min: 0, max: 255, standard: 0},
  {par: 99, name: 'User identification 2', min: 0, max: 255, standard: 0},
  {par: 101, name: 'Manufacturer', readOnly: true, hint: '97 = Doehler & Haass'},
  {par: 102, name: 'Decoder type', readOnly: true, hint: 'e.g. DH05C = 52, DH10C = 102, DH16A = 160'},
  {par: 103, name: 'Version number', readOnly: true},
  {par: 104, name: 'Version date', readOnly: true},
  {par: 105, name: 'Revision number', readOnly: true},
  {par: 106, name: 'Revision date', readOnly: true},
  {par: 141, name: 'Switch off functions for AUX3', min: 0, max: 255, standard: 0, hint: 'bit 0 = F1 … bit 7 = F8'},
  {par: 142, name: 'Switch off functions for AUX4', min: 0, max: 255, standard: 0, hint: 'bit 0 = F1 … bit 7 = F8'},
  {par: 143, name: 'Switch off functions for AUX5', min: 0, max: 255, standard: 0, hint: 'bit 0 = F1 … bit 7 = F8'},
  {par: 144, name: 'Switch off functions for AUX6', min: 0, max: 255, standard: 0, hint: 'bit 0 = F1 … bit 7 = F8'},
  {par: 145, name: 'Switch off timer AUX5', min: 0, max: 250, standard: 0, hint: 'x 100 ms, 0 = off'},
  {par: 146, name: 'Switch off timer AUX6', min: 0, max: 250, standard: 0, hint: 'x 100 ms, 0 = off'},
  {
    par: 147,
    name: 'Function of low beam',
    min: 0,
    max: 29,
    standard: 8,
    hint: 'only with par088 bit 4; 0 = off, 1…28 = F1…F28, 29 = F0 (light)'
  },
  {
    par: 148,
    name: 'Function of shunting mode',
    min: 0,
    max: 29,
    standard: 4,
    hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'
  },
  {
    par: 149,
    name: 'Function to disable delays',
    min: 0,
    max: 29,
    standard: 9,
    hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'
  },
  {par: 151, name: 'Coupling: approach timer', min: 0, max: 250, standard: 0, hint: 'x 100 ms, 0 = off'},
  {par: 152, name: 'Coupling: wait timer', min: 0, max: 250, standard: 0, hint: 'x 100 ms, 0 = off'},
  {par: 153, name: 'Coupling: departure timer', min: 0, max: 250, standard: 0, hint: 'x 100 ms, 0 = off'},
  {par: 154, name: 'Coupling: approach speed step', min: 0, max: 127, standard: 12},
  {par: 155, name: 'Coupling: departure speed step', min: 0, max: 127, standard: 12},
  {
    par: 156,
    name: 'Coupling settings',
    min: 0,
    max: 255,
    standard: 0,
    hint: '64 = coupling sequence off, 128 = only in shunting mode'
  },
  {par: 157, name: 'Function of AUX10', min: 0, max: 29, standard: 12, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 158, name: 'Function of AUX11', min: 0, max: 29, standard: 13, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 159, name: 'Function of AUX12', min: 0, max: 29, standard: 14, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 160, name: 'Conditions for low beam', min: 0, max: 161, standard: 0, hint: 'sum of conditions, see par161'},
  {
    par: 161,
    name: 'Conditions for front light',
    min: 0,
    max: 161,
    standard: 0,
    hint: 'add: 1 forward, 2 reverse, 3 standing, 6 driving, 9 F0 off, 18 F0 on, 27 not shunting, 54 shunting, 81/108/135 ignore in shunting'
  },
  {par: 162, name: 'Conditions for rear light', min: 0, max: 161, standard: 0, hint: 'sum of conditions, see par161'},
  {par: 163, name: 'Conditions for AUX1', min: 0, max: 161, standard: 0, hint: 'sum of conditions, see par161'},
  {par: 164, name: 'Conditions for AUX2', min: 0, max: 161, standard: 0, hint: 'sum of conditions, see par161'},
  {par: 165, name: 'Conditions for AUX3', min: 0, max: 161, standard: 0, hint: 'sum of conditions, see par161'},
  {par: 166, name: 'Conditions for AUX4', min: 0, max: 161, standard: 0, hint: 'sum of conditions, see par161'},
  {par: 167, name: 'Conditions for AUX5', min: 0, max: 161, standard: 0, hint: 'sum of conditions, see par161'},
  {par: 168, name: 'Conditions for AUX6', min: 0, max: 161, standard: 0, hint: 'sum of conditions, see par161'},
  {
    par: 169,
    name: 'Initial mapping',
    min: 0,
    max: 255,
    standard: 0,
    hint: 'outputs active as soon as the decoder is addressed'
  },
  {par: 401, name: 'Function swap F1', min: 0, max: 29, standard: 1, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 402, name: 'Function swap F2', min: 0, max: 29, standard: 2, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 403, name: 'Function swap F3', min: 0, max: 29, standard: 3, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 404, name: 'Function swap F4', min: 0, max: 29, standard: 4, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 405, name: 'Function swap F5', min: 0, max: 29, standard: 5, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 406, name: 'Function swap F6', min: 0, max: 29, standard: 6, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 407, name: 'Function swap F7', min: 0, max: 29, standard: 7, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 408, name: 'Function swap F8', min: 0, max: 29, standard: 8, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 409, name: 'Function swap F9', min: 0, max: 29, standard: 9, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 410, name: 'Function swap F10', min: 0, max: 29, standard: 10, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 411, name: 'Function swap F11', min: 0, max: 29, standard: 11, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 412, name: 'Function swap F12', min: 0, max: 29, standard: 12, hint: '0 = off, 1…28 = F1…F28, 29 = F0 (light)'},
  {par: 461, name: 'Dimming AUX3', min: 0, max: 31, standard: 31},
  {par: 463, name: 'Dimming AUX4', min: 0, max: 31, standard: 31},
  {par: 465, name: 'Dimming AUX5', min: 0, max: 31, standard: 31},
  {par: 467, name: 'Dimming AUX6', min: 0, max: 31, standard: 31},
];
