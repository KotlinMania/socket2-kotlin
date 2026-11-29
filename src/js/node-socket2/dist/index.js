'use strict';

const fs = require('fs');
const path = require('path');

const candidates = [
  path.join(__dirname, 'build', 'Release', 'socket2_native.node'),
  path.join(__dirname, 'build', 'Debug', 'socket2_native.node'),
  path.join(__dirname, '..', 'build', 'Release', 'socket2_native.node'),
  path.join(__dirname, '..', 'build', 'Debug', 'socket2_native.node'),
];

for (const candidate of candidates) {
  if (fs.existsSync(candidate)) {
    module.exports = require(candidate);
    return;
  }
}

throw new Error('Could not locate compiled socket2_native.node N-API addon');
