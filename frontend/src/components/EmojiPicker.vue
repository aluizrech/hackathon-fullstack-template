<script setup>
const emit = defineEmits(['pick'])

const EMOJIS = [
  '😀','😃','😄','😁','😆','😅','😂','🤣','😊','😇','🙂','🙃','😉','😌','😍','🥰',
  '😘','😗','😙','😚','😋','😛','😝','😜','🤪','🤨','🧐','🤓','😎','🤩','🥳','😏',
  '😒','😞','😔','😟','😕','🙁','😣','😖','😫','😩','🥺','😢','😭','😤','😠','😡',
  '🤯','😳','🥵','🥶','😱','😨','😰','😥','😓','🤗','🤔','🤭','🤫','🤥','😶','😐',
  '😑','😬','🙄','😯','😦','😧','😮','😲','🥱','😴','🤤','😪','😵','🤐','🥴','🤢',
  '🤮','🤧','😷','🤒','🤕','🤑','🤠','😈','👿','👹','👺','🤡','💩','👻','💀','☠️',
  '👍','👎','👏','🙌','🤝','👊','✊','🤛','🤜','🤞','✌️','🤟','🤘','👌','🤌','🤏',
  '👋','🤚','🖐️','✋','🖖','💪','🦾','🖕','✍️','🙏','🦶','🦵','🦿','💄','👄','🦷',
  '❤️','🧡','💛','💚','💙','💜','🖤','🤍','🤎','💔','❣️','💕','💞','💓','💗','💖',
  '💘','💝','💟','☮️','✝️','☯️','🔥','💥','✨','⭐','🌟','💫','⚡','❄️','🌈','🎉',
  '🎊','🎈','🎁','🏆','🥇','🎯','🎮','🎲','🎭','🎨','🎬','🎤','🎵','🎶','🎸','🥁',
]

function pick(e) {
  emit('pick', e)
}
</script>

<template>
  <div class="emoji-picker" @click.stop>
    <div class="grid">
      <button
        v-for="emoji in EMOJIS"
        :key="emoji"
        class="emoji-btn"
        @click="pick(emoji)"
        :title="emoji"
      >{{ emoji }}</button>
    </div>
  </div>
</template>

<style scoped>
.emoji-picker {
  background: #1e1e2e;
  border: 1px solid #45475a;
  border-radius: 10px;
  padding: 8px;
  box-shadow: 0 8px 24px rgba(0,0,0,0.4);
  width: 280px;
}
.grid {
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 2px;
  max-height: 200px;
  overflow-y: auto;
}
.emoji-btn {
  background: none;
  border: none;
  font-size: 1.3rem;
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  line-height: 1;
  transition: background 0.1s;
}
.emoji-btn:hover {
  background: #313244;
}
</style>
