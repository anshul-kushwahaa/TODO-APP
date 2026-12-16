const API = ['localhost', '127.0.0.1'].includes(location.hostname)? 'http://localhost:8080' : '';
const list = document.getElementById('list');
async function loadTodos() {
    const response = await fetch(API + '/api/todos');
    const todos = await response.json();
    list.innerHTML = '';
    for (const todo of todos) {
        const li = document.createElement('li');
        li.textContent = todo.title;
        list.appendChild(li);
        }
    }
    loadTodos();