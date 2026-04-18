import fs from 'fs';

function loadPrompt(name) {
  return fs.readFileSync(`./prompts/${name}.txt`, 'utf-8');
}

function run() {
  const input = process.argv[2];

  const architect = loadPrompt('architect');
  const developer = loadPrompt('developer');
  const reviewer = loadPrompt('reviewer');

  console.log('--- ARCHITECT ---');
  console.log(architect.replace('{{INPUT}}', input));

  console.log('--- DEVELOPER ---');
  console.log(developer.replace('{{INPUT}}', input));

  console.log('--- REVIEWER ---');
  console.log(reviewer.replace('{{INPUT}}', input));
}

run();