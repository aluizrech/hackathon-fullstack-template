import SockJS from 'sockjs-client';
import Stomp from 'stompjs';

let stompClient = null;

export function connect(onMessage) {
  const socket = new SockJS('http://localhost:8080/ws');
  stompClient = Stomp.over(socket);

  stompClient.connect({}, () => {
    stompClient.subscribe('/topic/messages', (msg) => {
      onMessage(msg.body);
    });
  });
}

export function sendMessage(message) {
  stompClient.send("/app/send", {}, message);
}
