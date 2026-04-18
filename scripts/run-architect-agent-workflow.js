import fs from 'fs';
import fetch from 'node-fetch';

// ===== CONFIG =====
const OPENAI_API_KEY = process.env.OPENAI_API_KEY;

// ===== HELPERS =====
function loadPrompt(name) {
  return fs.readFileSync(`./prompts/${name}.txt`, 'utf-8');
}

// ===== GPT CALL =====
async function refineRequirements(input) {

  const architect = loadPrompt('architect');
  const prompt = architect.replace('{{INPUT}}', input);
/*
  const response = await fetch('https://api.openai.com/v1/chat/completions', {
    method: 'POST',
    headers: {
      'Authorization': `Bearer ${OPENAI_API_KEY}`,
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({
      model: 'gpt-5.3',
      messages: [
        {
          role: 'system',
          content: `You are a senior product analyst.

Your job is to:
- clarify the requirement
- remove ambiguity
- structure it for software architecture usage
- expand missing details if needed

Output format:
- Summary
- Functional requirements
- Non-functional requirements
- Edge cases

Keep it concise but complete.`
        },
        {
          role: 'user',
          content: prompt
        }
      ]
    })
  });

  const data = await response.json();
  return data.choices[0].message.content;*/
  return prompt;
}

// ===== MAIN =====
async function run() {
  const input = process.argv[2];

  if (!input) {
    console.error('Provide input requirement');
    process.exit(1);
  }

  console.log('\n--- REFINED REQUIREMENTS (GPT) ---\n');

  const refined = await refineRequirements(input);

  console.log(refined);
}

run();